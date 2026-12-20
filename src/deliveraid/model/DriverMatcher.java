/*
 * File: DriverMatcher.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.model;

import java.util.Comparator;
import java.util.List;
import java.util.function.IntFunction;

/**
 * Suggests the nearest available driver for a job.
 * <p>
 * "Nearest" is measured from where each driver will be once their current work
 * is done: the last stop of their planned route (see {@link RoutePlanner}). A
 * driver with no open jobs is free now and comes first. Busy drivers follow,
 * the one whose route ends closest to the job's pickup first, then the one with
 * fewer open jobs. The suggestion is only a suggestion: the dispatcher still
 * chooses and clicks Assign.
 *
 * @author James Lee
 */
public final class DriverMatcher {

	/**
	 * One driver's fit for a job.
	 *
	 * @param driver     the driver
	 * @param openJobs   how many open jobs the driver has, not counting this one
	 * @param distanceKm from the end of the driver's route to the job's pickup;
	 *                   0 for a free driver
	 */
	public record Match(Driver driver, int openJobs, double distanceKm) {
	}

	private DriverMatcher() {
	}

	/**
	 * Picks the best driver for a job.
	 *
	 * @param job      the job to assign, or null to pick the least busy driver
	 * @param drivers  the active drivers
	 * @param openJobs every assigned or picked-up job
	 * @param location looks up a location by its ID
	 * @return the best driver, or null if there is no active driver
	 */
	public static Driver suggest(Job job, List<Driver> drivers, List<Job> openJobs, IntFunction<Location> location) {
		return rank(job, drivers, openJobs, location).stream().findFirst().map(Match::driver).orElse(null);
	}

	/**
	 * Ranks every driver for a job, best first.
	 *
	 * @param job      the job to assign, or null to rank by open jobs only
	 * @param drivers  the active drivers
	 * @param openJobs every assigned or picked-up job
	 * @param location looks up a location by its ID
	 * @return the drivers' matches, best first
	 */
	public static List<Match> rank(Job job, List<Driver> drivers, List<Job> openJobs,
			IntFunction<Location> location) {
		Location pickup = job == null ? null : location.apply(job.getPickupLocationId());
		return drivers.stream().map(d -> match(d, job, pickup, openJobs, location))
				.sorted(Comparator.comparing((Match m) -> m.openJobs() > 0).thenComparingDouble(Match::distanceKm)
						.thenComparingInt(Match::openJobs))
				.toList();
	}

	/**
	 * Measures one driver against a job.
	 *
	 * @param driver   the driver
	 * @param job      the job, or null
	 * @param pickup   the job's pickup location, or null
	 * @param openJobs every assigned or picked-up job
	 * @param location looks up a location by its ID
	 * @return the driver's match
	 */
	private static Match match(Driver driver, Job job, Location pickup, List<Job> openJobs,
			IntFunction<Location> location) {
		List<Job> theirs = openJobs.stream()
				.filter(j -> j.getDriverId() != null && j.getDriverId() == driver.getId())
				.filter(j -> job == null || j.getId() != job.getId()).toList();
		if (theirs.isEmpty() || pickup == null) {
			return new Match(driver, theirs.size(), 0);
		}
		List<RoutePlanner.Stop> route = RoutePlanner.order(theirs, location);
		double km = route.isEmpty() ? 0 : RoutePlanner.distanceKm(route.get(route.size() - 1).location(), pickup);
		return new Match(driver, theirs.size(), km);
	}
}
