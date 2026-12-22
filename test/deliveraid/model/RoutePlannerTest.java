package deliveraid.model;

import static deliveraid.support.Fixtures.job;
import static deliveraid.support.Fixtures.location;
import static deliveraid.support.Fixtures.lookup;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import deliveraid.model.RoutePlanner.Stop;

@DisplayName("RoutePlanner: distances and nearest-neighbour stop order")
class RoutePlannerTest {

	private static final Location OTTAWA = location(1, 45.4215, -75.6972);
	private static final Location MONTREAL = location(2, 45.5017, -73.5673);

	@Test
	void distanceBetweenOttawaAndMontrealIsAbout166Km() {
		double km = RoutePlanner.distanceKm(OTTAWA, MONTREAL);
		assertEquals(166, km, 3);
	}

	@Test
	void distanceIsSymmetricAndZeroToItself() {
		assertEquals(0, RoutePlanner.distanceKm(OTTAWA, OTTAWA), 1e-9);
		assertEquals(RoutePlanner.distanceKm(OTTAWA, MONTREAL), RoutePlanner.distanceKm(MONTREAL, OTTAWA), 1e-9);
	}

	@Test
	void everyPickupComesBeforeItsDropoff() {
		IntFunction<Location> at = lookup(location(1, 45.40, -75.70), location(2, 45.45, -75.60),
				location(3, 45.38, -75.75), location(4, 45.42, -75.65), location(5, 45.30, -75.90),
				location(6, 45.50, -75.50));
		List<Job> jobs = List.of(job(101, 1, 2, JobStatus.ASSIGNED, 1), job(102, 3, 4, JobStatus.ASSIGNED, 1),
				job(103, 5, 6, JobStatus.ASSIGNED, 1));

		List<Stop> route = RoutePlanner.order(jobs, at);

		assertEquals(6, route.size());
		Set<Integer> picked = new HashSet<>();
		for (Stop s : route) {
			if (s.pickup()) {
				picked.add(s.job().getId());
			} else {
				assertTrue(picked.contains(s.job().getId()), "drop-off before pickup for J-" + s.job().getId());
			}
		}
	}

	@Test
	void pickedUpJobsNeedOnlyADropoffStop() {
		IntFunction<Location> at = lookup(location(1, 45.40, -75.70), location(2, 45.45, -75.60));
		List<Stop> route = RoutePlanner.order(List.of(job(101, 1, 2, JobStatus.PICKED_UP, 1)), at);

		assertEquals(1, route.size());
		assertFalse(route.get(0).pickup());
		assertEquals(2, route.get(0).location().getId());
	}

	@Test
	void choosesTheNearestAllowedStopEachTime() {
		// Pickups at 0, 10 and 20 km east of the start along one line; drop-offs just past each pickup.
		IntFunction<Location> at = lookup(location(1, 45.0, -75.000), location(2, 45.0, -74.999),
				location(3, 45.0, -74.873), location(4, 45.0, -74.872), location(5, 45.0, -74.746),
				location(6, 45.0, -74.745));
		List<Job> jobs = List.of(job(101, 1, 2, JobStatus.ASSIGNED, 1), job(102, 3, 4, JobStatus.ASSIGNED, 1),
				job(103, 5, 6, JobStatus.ASSIGNED, 1));

		List<Integer> visited = new ArrayList<>();
		RoutePlanner.order(jobs, at).forEach(s -> visited.add(s.location().getId()));

		assertEquals(List.of(1, 2, 3, 4, 5, 6), visited);
	}

	@Test
	void jobsWithAMissingLocationAreSkipped() {
		IntFunction<Location> at = lookup(location(1, 45.40, -75.70));
		assertTrue(RoutePlanner.order(List.of(job(101, 1, 99, JobStatus.ASSIGNED, 1)), at).isEmpty());
	}
}
