package deliveraid.model;

import static deliveraid.support.Fixtures.driver;
import static deliveraid.support.Fixtures.job;
import static deliveraid.support.Fixtures.location;
import static deliveraid.support.Fixtures.lookup;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.function.IntFunction;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("DriverMatcher: Suggest driver")
class DriverMatcherTest {

	private final IntFunction<Location> at = lookup(location(1, 45.40, -75.70), location(2, 45.41, -75.69),
			location(3, 45.30, -75.90), location(4, 45.42, -75.68), location(5, 45.60, -75.20));

	private final Driver ana = driver(1, "Ana");
	private final Driver ben = driver(2, "Ben");
	private final Driver cam = driver(3, "Cam");

	private final Job unassigned = job(200, 1, 2, JobStatus.REQUESTED, null);

	@Test
	void aFreeDriverIsSuggestedFirst() {
		List<Job> open = List.of(job(101, 3, 4, JobStatus.ASSIGNED, ana.getId()));
		assertEquals(ben, DriverMatcher.suggest(unassigned, List.of(ana, ben), open, at));
	}

	@Test
	void whenAllAreBusyTheDriverEndingNearestThePickupWins() {
		// Ana's last stop (4) is about 2 km from pickup 1; Ben's last stop (5) is about 45 km away.
		List<Job> open = List.of(job(101, 3, 4, JobStatus.ASSIGNED, ana.getId()),
				job(102, 3, 5, JobStatus.ASSIGNED, ben.getId()));
		assertEquals(ana, DriverMatcher.suggest(unassigned, List.of(ben, ana), open, at));
	}

	@Test
	void rankListsFreeDriversBeforeBusyOnes() {
		List<Job> open = List.of(job(101, 3, 4, JobStatus.ASSIGNED, ana.getId()));
		List<DriverMatcher.Match> ranked = DriverMatcher.rank(unassigned, List.of(ana, ben, cam), open, at);
		assertEquals(0, ranked.get(0).openJobs());
		assertEquals(0, ranked.get(1).openJobs());
		assertEquals(ana, ranked.get(2).driver());
	}

	@Test
	void theJobBeingAssignedDoesNotCountAgainstItsCurrentDriver() {
		Job reassign = job(101, 1, 2, JobStatus.ASSIGNED, ana.getId());
		List<DriverMatcher.Match> ranked = DriverMatcher.rank(reassign, List.of(ana), List.of(reassign), at);
		assertEquals(0, ranked.get(0).openJobs());
	}

	@Test
	void noDriversMeansNoSuggestion() {
		assertNull(DriverMatcher.suggest(unassigned, List.of(), List.of(), at));
	}
}
