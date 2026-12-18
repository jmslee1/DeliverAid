/*
 * File: DaoTest.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.demo;

import java.time.LocalDateTime;
import java.util.List;

import deliveraid.dao.ClientDAO;
import deliveraid.dao.ClientDAOImpl;
import deliveraid.dao.CustodyEventDAO;
import deliveraid.dao.CustodyEventDAOImpl;
import deliveraid.dao.DBConnection;
import deliveraid.dao.DriverDAO;
import deliveraid.dao.DriverDAOImpl;
import deliveraid.dao.DriverScore;
import deliveraid.dao.JobDAO;
import deliveraid.dao.JobDAOImpl;
import deliveraid.dao.LocationDAO;
import deliveraid.dao.LocationDAOImpl;
import deliveraid.dao.TempReadingDAO;
import deliveraid.dao.TempReadingDAOImpl;
import deliveraid.model.Client;
import deliveraid.model.CustodyEvent;
import deliveraid.model.DeliverAidException;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;
import deliveraid.model.Location;
import deliveraid.model.TempReading;

/**
 * Tests every DAO against an in-memory database, so the app's own database
 * file is never touched. Prints PASS or FAIL for each check and a total.
 *
 * @author James Lee
 */
public final class DaoTest {

	/** Number of checks that passed. */
	private static int passed;

	/** Number of checks that failed. */
	private static int failed;

	private DaoTest() {
	}

	/**
	 * Runs the checks.
	 *
	 * @param args not used
	 * @throws Exception if the database cannot be set up
	 */
	public static void main(String[] args) throws Exception {
		DBConnection.useDatabase(DBConnection.MEMORY_URL);

		ClientDAO clients = new ClientDAOImpl();
		LocationDAO locations = new LocationDAOImpl();
		DriverDAO drivers = new DriverDAOImpl();
		JobDAO jobs = new JobDAOImpl();
		CustodyEventDAO events = new CustodyEventDAOImpl();
		TempReadingDAO readings = new TempReadingDAOImpl();

		// Clients
		Client clinic = new Client();
		clinic.setName("Clinic A");
		clinic.setType("Clinic");
		clinic.setPhone("613-555-0101");
		clients.insert(clinic);
		check("client insert sets ID", clinic.getId() > 0);
		clinic.setPhone("613-555-0199");
		clients.update(clinic);
		check("client update saved", clients.findAll().get(0).getPhone().equals("613-555-0199"));

		// Locations
		Location from = location(clinic, "Front desk", 45.4072, -75.6880);
		Location to = location(clinic, "West wing", 45.4050, -75.6905);
		locations.insert(from);
		locations.insert(to);
		check("two locations stored", locations.findAll().size() == 2);
		check("location count for client", locations.countForClient(clinic.getId()) == 2);

		// Drivers
		Driver driver = new Driver();
		driver.setName("Driver 1");
		driver.setPin("1111");
		driver.setActive(true);
		drivers.insert(driver);
		check("driver stored as active", drivers.findById(driver.getId()).isActive());

		// Jobs
		LocalDateTime now = LocalDateTime.now().withNano(0);
		Job job = new Job();
		job.setClientId(clinic.getId());
		job.setPickupLocationId(from.getId());
		job.setDropoffLocationId(to.getId());
		job.setPickupBy(now.plusMinutes(30));
		job.setDropoffBy(now.plusHours(2));
		job.setTempMin(2);
		job.setTempMax(8);
		jobs.insert(job, "dispatcher");
		check("first job is numbered 101", job.getId() == 101);
		check("new job is REQUESTED", jobs.findById(job.getId()).getStatus() == JobStatus.REQUESTED);
		check("insert wrote one custody event", events.findByJob(job.getId()).size() == 1);

		// Lifecycle and transactions
		jobs.advance(job.getId(), JobStatus.ASSIGNED, driver.getId(), "dispatcher", "");
		check("assign sets driver", jobs.findById(job.getId()).getDriverId() == driver.getId());

		try {
			jobs.advance(job.getId(), JobStatus.DELIVERED, null, "dispatcher", "");
			check("illegal move refused", false);
		} catch (DeliverAidException e) {
			check("illegal move refused", e.getCode() == JobDAOImpl.ILLEGAL_MOVE);
		}
		check("refused move rolled back: status unchanged",
				jobs.findById(job.getId()).getStatus() == JobStatus.ASSIGNED);
		check("refused move rolled back: no extra event", events.findByJob(job.getId()).size() == 2);

		jobs.advance(job.getId(), JobStatus.PICKED_UP, null, "Driver 1", "");
		jobs.advance(job.getId(), JobStatus.DELIVERED, null, "Driver 1", "");
		check("job delivered", jobs.findById(job.getId()).getStatus() == JobStatus.DELIVERED);
		check("driver has no open jobs", jobs.countOpenForDriver(driver.getId()) == 0);

		List<CustodyEvent> trail = events.findByJob(job.getId());
		check("custody trail has 4 events", trail.size() == 4);
		System.out.println("  Custody trail:");
		for (CustodyEvent e : trail) {
			System.out.println("    " + e);
		}

		// Ranking
		List<DriverScore> ranking = jobs.onTimeRanking();
		check("ranking counts the on-time delivery",
				ranking.size() == 1 && ranking.get(0).onTimeDeliveries() == 1);

		// Temperature readings
		TempReading r = new TempReading();
		r.setJobId(job.getId());
		r.setDriverId(driver.getId());
		r.setCelsius(5.4);
		r.setTime(now);
		readings.insert(r);
		check("latest reading found", readings.latestForJob(job.getId()).getCelsius() == 5.4);

		// Foreign keys and cascade
		try {
			clients.delete(clinic.getId());
			check("deleting a client in use is blocked", false);
		} catch (java.sql.SQLException e) {
			check("deleting a client in use is blocked", true);
		}
		jobs.delete(job.getId());
		check("deleting a job removes its events", events.findByJob(job.getId()).isEmpty());
		check("deleting a job removes its readings", readings.findByJob(job.getId()).isEmpty());

		System.out.println();
		System.out.println(passed + " passed, " + failed + " failed");
	}

	private static Location location(Client client, String label, double lat, double lon) {
		Location l = new Location();
		l.setClientId(client.getId());
		l.setLabel(label);
		l.setAddress("123 Main St");
		l.setPostalCode("K1S 1A1");
		l.setLat(lat);
		l.setLon(lon);
		return l;
	}

	private static void check(String name, boolean ok) {
		if (ok) {
			passed++;
			System.out.println("PASS  " + name);
		} else {
			failed++;
			System.out.println("FAIL  " + name);
		}
	}
}
