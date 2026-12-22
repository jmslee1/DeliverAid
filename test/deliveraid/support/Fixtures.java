package deliveraid.support;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;

import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;
import deliveraid.model.Location;

/** Small builders for model objects used across tests. */
public final class Fixtures {

	private Fixtures() {
	}

	public static Location location(int id, double lat, double lon) {
		Location l = new Location();
		l.setId(id);
		l.setLabel("L" + id);
		l.setAddress(id + " Test St");
		l.setLat(lat);
		l.setLon(lon);
		return l;
	}

	public static Job job(int id, int pickupId, int dropoffId, JobStatus status, Integer driverId) {
		Job j = new Job();
		j.setId(id);
		j.setPickupLocationId(pickupId);
		j.setDropoffLocationId(dropoffId);
		j.setStatus(status);
		j.setDriverId(driverId);
		j.setPickupBy(LocalDateTime.of(2026, 1, 5, 9, 0));
		j.setDropoffBy(LocalDateTime.of(2026, 1, 5, 11, 0));
		j.setTempMin(2);
		j.setTempMax(8);
		return j;
	}

	public static Driver driver(int id, String name) {
		Driver d = new Driver();
		d.setId(id);
		d.setName(name);
		d.setPin("1111");
		d.setActive(true);
		return d;
	}

	/** A location lookup backed by a map, standing in for the location DAO. */
	public static IntFunction<Location> lookup(Location... locations) {
		Map<Integer, Location> byId = new HashMap<>();
		for (Location l : locations) {
			byId.put(l.getId(), l);
		}
		return byId::get;
	}
}
