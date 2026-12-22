package deliveraid.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import deliveraid.dao.DriverDAOImpl;
import deliveraid.dao.JobDAOImpl;
import deliveraid.dao.LocationDAOImpl;
import deliveraid.dao.Transition;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;
import deliveraid.support.DriverSocket;
import deliveraid.support.TestData;

/**
 * Starts a real DispatchServer on free ports and drives it over TCP and UDP the way the Swing driver app does.
 */
@DisplayName("DispatchServer protocol over TCP/UDP")
class DispatchServerIT {

	private final JobDAOImpl jobs = new JobDAOImpl();
	private DispatchServer server;
	private TestData data;
	private Driver ana;
	private Driver ben;

	@BeforeEach
	void startServer() throws Exception {
		data = TestData.freshDatabase();
		ana = data.driver("Ana", "1234");
		ben = data.driver("Ben", "5678");
		server = new DispatchServer(0, 0, new DriverDAOImpl(), jobs, new LocationDAOImpl(), new TelemetryProcessor());
		server.start();
	}

	@AfterEach
	void stopServer() throws InterruptedException {
		server.stop();
	}

	private Job assignedTo(Driver d) throws Exception {
		Job job = data.job();
		return jobs.advance(job.getId(), JobStatus.ASSIGNED, d.getId(), "dispatcher", d.getName()).job();
	}

	@Test
	void aWrongPinIsDenied() throws Exception {
		try (DriverSocket driver = new DriverSocket(server.getPort())) {
			driver.send(Protocol.HELLO, ana.getId(), "0000");
			assertEquals("DENIED\tWrong driver ID or PIN, or the driver is not active.", driver.expect(Protocol.DENIED));
		}
	}

	@Test
	void loginSendsWelcomeThenTheDriversOpenJobs() throws Exception {
		Job job = assignedTo(ana);
		try (DriverSocket driver = new DriverSocket(server.getPort())) {
			driver.login(ana.getId(), "1234", "Ana");
			String assign = driver.expect(Protocol.ASSIGN, job.getId());
			assertEquals("ASSIGNED", Protocol.fields(assign)[2]);
			assertTrue(server.isOnline(ana.getId()));
		}
	}

	@Test
	void aPickupIsAcknowledgedAndSaved() throws Exception {
		Job job = assignedTo(ana);
		try (DriverSocket driver = new DriverSocket(server.getPort()).login(ana.getId(), "1234", "Ana")) {
			driver.send(Protocol.EVENT, job.getId(), JobStatus.PICKED_UP, "Cooler sealed");
			driver.expect(Protocol.ACK, job.getId(), JobStatus.PICKED_UP);
		}
		assertEquals(JobStatus.PICKED_UP, jobs.findById(job.getId()).getStatus());
	}

	@Test
	void aDriverCannotMoveSomeoneElsesJob() throws Exception {
		Job bensJob = assignedTo(ben);
		try (DriverSocket driver = new DriverSocket(server.getPort()).login(ana.getId(), "1234", "Ana")) {
			driver.send(Protocol.EVENT, bensJob.getId(), JobStatus.PICKED_UP, "");
			assertEquals("ERR\tThis job is not assigned to you.", driver.expect(Protocol.ERR));
		}
		assertEquals(JobStatus.ASSIGNED, jobs.findById(bensJob.getId()).getStatus());
	}

	@Test
	void aWarmReadingOverUdpRaisesAnAlert() throws Exception {
		Job job = assignedTo(ana);
		try (DriverSocket driver = new DriverSocket(server.getPort()).login(ana.getId(), "1234", "Ana")) {
			driver.send(Protocol.EVENT, job.getId(), JobStatus.PICKED_UP, "");
			driver.expect(Protocol.ACK, job.getId());
			DriverSocket.sendTelemetry(server.getTelemetryPort(), ana.getId(), job.getId(), 5.0);
			DriverSocket.sendTelemetry(server.getTelemetryPort(), ana.getId(), job.getId(), 9.6);
			assertEquals("ALERT\t" + job.getId() + "\t9.6\t2.0\t8.0", driver.expect(Protocol.ALERT, job.getId()));
		}
	}

	@Test
	void reassigningMovesTheJobBetweenDrivers() throws Exception {
		Job job = assignedTo(ana);
		Job bensJob = assignedTo(ben);
		try (DriverSocket a = new DriverSocket(server.getPort()).login(ana.getId(), "1234", "Ana");
				DriverSocket b = new DriverSocket(server.getPort()).login(ben.getId(), "5678", "Ben")) {
			// Each login is complete once the driver's open jobs have arrived; only then change the database.
			a.expect(Protocol.ASSIGN, job.getId());
			b.expect(Protocol.ASSIGN, bensJob.getId());
			Transition t = jobs.advance(job.getId(), JobStatus.ASSIGNED, ben.getId(), "dispatcher", "Ben");
			server.pushJob(t.job(), ana.getId());
			a.expect(Protocol.REMOVE, job.getId());
			b.expect(Protocol.ASSIGN, job.getId());
		}
	}

	@Test
	void aDeliveredJobIsAcknowledgedThenRemoved() throws Exception {
		Job job = assignedTo(ana);
		try (DriverSocket driver = new DriverSocket(server.getPort()).login(ana.getId(), "1234", "Ana")) {
			driver.send(Protocol.EVENT, job.getId(), JobStatus.PICKED_UP, "");
			driver.expect(Protocol.ACK, job.getId(), JobStatus.PICKED_UP);
			driver.send(Protocol.EVENT, job.getId(), JobStatus.DELIVERED, "");
			driver.expect(Protocol.ACK, job.getId(), JobStatus.DELIVERED);
			driver.expect(Protocol.REMOVE, job.getId());
		}
	}

	@Test
	void byeTakesTheDriverOffline() throws Exception {
		try (DriverSocket driver = new DriverSocket(server.getPort()).login(ana.getId(), "1234", "Ana")) {
			driver.send(Protocol.BYE);
			long deadline = System.currentTimeMillis() + 3000;
			while (server.isOnline(ana.getId()) && System.currentTimeMillis() < deadline) {
				Thread.sleep(50);
			}
		}
		assertFalse(server.isOnline(ana.getId()));
	}
}
