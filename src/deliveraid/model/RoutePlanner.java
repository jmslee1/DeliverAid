/*
 * File: RoutePlanner.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;

/**
 * Orders a driver's pickups and drop-offs into a route using the nearest
 * neighbour rule: from the current stop, always go to the closest stop that is
 * allowed next. A job's drop-off is only allowed after its pickup.
 *
 * @author James Lee
 */
public final class RoutePlanner {

	/** Mean radius of the Earth in kilometres. */
	private static final double EARTH_RADIUS_KM = 6371.0;

	/**
	 * One stop on a route.
	 *
	 * @param job      the job the stop belongs to
	 * @param location where the stop is
	 * @param pickup   true for a pickup, false for a drop-off
	 */
	public record Stop(Job job, Location location, boolean pickup) {
	}

	private RoutePlanner() {
	}

	/**
	 * Orders the stops for a set of jobs. Jobs already picked up contribute only
	 * their drop-off.
	 *
	 * @param jobs     the driver's open jobs
	 * @param location looks up a location by its ID
	 * @return the stops in visiting order
	 */
	public static List<Stop> order(List<Job> jobs, IntFunction<Location> location) {
		List<Stop> waiting = new ArrayList<>();
		Set<Integer> pickedUp = new HashSet<>();
		for (Job job : jobs) {
			Location pickup = location.apply(job.getPickupLocationId());
			Location dropoff = location.apply(job.getDropoffLocationId());
			if (pickup == null || dropoff == null) {
				continue;
			}
			if (job.getStatus() == JobStatus.PICKED_UP) {
				pickedUp.add(job.getId());
			} else {
				waiting.add(new Stop(job, pickup, true));
			}
			waiting.add(new Stop(job, dropoff, false));
		}

		List<Stop> route = new ArrayList<>();
		Location here = null;
		while (!waiting.isEmpty()) {
			Stop best = null;
			double bestKm = Double.MAX_VALUE;
			for (Stop stop : waiting) {
				boolean allowed = stop.pickup() || pickedUp.contains(stop.job().getId());
				if (!allowed) {
					continue;
				}
				double km = here == null ? 0 : distanceKm(here, stop.location());
				if (km < bestKm) {
					best = stop;
					bestKm = km;
				}
			}
			if (best == null) {
				break;
			}
			route.add(best);
			waiting.remove(best);
			if (best.pickup()) {
				pickedUp.add(best.job().getId());
			}
			here = best.location();
		}
		return route;
	}

	/**
	 * Returns the straight-line distance between two locations (haversine
	 * formula).
	 *
	 * @param a first location
	 * @param b second location
	 * @return distance in kilometres
	 */
	public static double distanceKm(Location a, Location b) {
		double lat1 = Math.toRadians(a.getLat());
		double lat2 = Math.toRadians(b.getLat());
		double dLat = lat2 - lat1;
		double dLon = Math.toRadians(b.getLon() - a.getLon());
		double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
				+ Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
		return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(h));
	}
}
