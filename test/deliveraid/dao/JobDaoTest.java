package deliveraid.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import deliveraid.model.CustodyEvent;
import deliveraid.model.DeliverAidException;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;
import deliveraid.support.TestData;

@DisplayName("JobDAO against in-memory SQLite")
class JobDaoTest {

	private final JobDAO jobs = new JobDAOImpl();
	private final CustodyEventDAO events = new CustodyEventDAOImpl();
	private TestData data;
	private Driver driver;

	@BeforeEach
	void freshDatabase() throws SQLException {
		data = TestData.freshDatabase();
		driver = data.driver("Driver 1", "1111");
	}

	@Test
	void jobsAreNumberedFrom101() throws SQLException {
		assertEquals(101, data.job().getId());
		assertEquals(102, data.job().getId());
	}

	@Test
	void aNewJobIsRequestedWithOneCustodyEvent() throws SQLException {
		Job job = data.job();
		assertEquals(JobStatus.REQUESTED, jobs.findById(job.getId()).getStatus());
		assertEquals(1, events.findByJob(job.getId()).size());
	}

	@Test
	void assigningSetsTheDriverAndAddsAnEvent() throws Exception {
		Job job = data.job();
		jobs.advance(job.getId(), JobStatus.ASSIGNED, driver.getId(), "dispatcher", "");
		assertEquals(driver.getId(), jobs.findById(job.getId()).getDriverId());
		assertEquals(2, events.findByJob(job.getId()).size());
	}

	@Test
	void anIllegalMoveIsRefusedAndRolledBack() throws Exception {
		Job job = data.job();
		jobs.advance(job.getId(), JobStatus.ASSIGNED, driver.getId(), "dispatcher", "");

		DeliverAidException e = assertThrows(DeliverAidException.class,
				() -> jobs.advance(job.getId(), JobStatus.DELIVERED, null, "dispatcher", ""));

		assertEquals(JobDAOImpl.ILLEGAL_MOVE, e.getCode());
		assertEquals(JobStatus.ASSIGNED, jobs.findById(job.getId()).getStatus(), "status unchanged");
		assertEquals(2, events.findByJob(job.getId()).size(), "no extra custody event");
	}

	@Test
	void aFullLifecycleLeavesAFourEventCustodyTrail() throws Exception {
		Job job = data.job();
		jobs.advance(job.getId(), JobStatus.ASSIGNED, driver.getId(), "dispatcher", "");
		jobs.advance(job.getId(), JobStatus.PICKED_UP, null, "Driver 1", "Cooler sealed");
		jobs.advance(job.getId(), JobStatus.DELIVERED, null, "Driver 1", "");

		List<CustodyEvent> trail = events.findByJob(job.getId());
		assertEquals(4, trail.size());
		assertEquals(JobStatus.DELIVERED, jobs.findById(job.getId()).getStatus());
		assertEquals(0, jobs.countOpenForDriver(driver.getId()));
	}

	@Test
	void onTimeRankingCountsDeliveriesBeforeTheDeadline() throws Exception {
		Job job = data.job();
		jobs.advance(job.getId(), JobStatus.ASSIGNED, driver.getId(), "dispatcher", "");
		jobs.advance(job.getId(), JobStatus.PICKED_UP, null, "Driver 1", "");
		jobs.advance(job.getId(), JobStatus.DELIVERED, null, "Driver 1", "");

		List<DriverScore> ranking = jobs.onTimeRanking();
		assertEquals(1, ranking.size());
		assertEquals(1, ranking.get(0).onTimeDeliveries());
	}

	@Test
	void aClientWithJobsCannotBeDeleted() throws SQLException {
		data.job();
		assertThrows(SQLException.class, () -> new ClientDAOImpl().delete(data.client.getId()));
	}

	@Test
	void deletingAJobRemovesItsCustodyEvents() throws SQLException {
		Job job = data.job();
		jobs.delete(job.getId());
		assertTrue(events.findByJob(job.getId()).isEmpty());
	}
}
