package deliveraid.support;

import java.sql.SQLException;
import java.time.LocalDateTime;

import deliveraid.dao.ClientDAOImpl;
import deliveraid.dao.DBConnection;
import deliveraid.dao.DriverDAOImpl;
import deliveraid.dao.JobDAOImpl;
import deliveraid.dao.LocationDAOImpl;
import deliveraid.model.Client;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.Location;

/** Seeds a fresh in-memory database with one client, two locations and drivers on demand. */
public final class TestData {

	public final Client client;
	public final Location pickup;
	public final Location dropoff;

	private TestData(Client client, Location pickup, Location dropoff) {
		this.client = client;
		this.pickup = pickup;
		this.dropoff = dropoff;
	}

	/** Replaces the database with an empty in-memory one and adds a client with two locations. */
	public static TestData freshDatabase() throws SQLException {
		DBConnection.useDatabase(DBConnection.MEMORY_URL);
		Client c = new Client();
		c.setName("Clinic A");
		c.setType("Clinic");
		c.setPhone("613-555-0101");
		new ClientDAOImpl().insert(c);
		return new TestData(c, location(c, "Front desk", 45.4072, -75.6880), location(c, "West wing", 45.4050, -75.6905));
	}

	private static Location location(Client c, String label, double lat, double lon) throws SQLException {
		Location l = new Location();
		l.setClientId(c.getId());
		l.setLabel(label);
		l.setAddress(label + ", Ottawa");
		l.setLat(lat);
		l.setLon(lon);
		return new LocationDAOImpl().insert(l);
	}

	public Driver driver(String name, String pin) throws SQLException {
		Driver d = new Driver();
		d.setName(name);
		d.setPin(pin);
		d.setActive(true);
		return new DriverDAOImpl().insert(d);
	}

	public Job job(LocalDateTime dropoffBy) throws SQLException {
		Job j = new Job();
		j.setClientId(client.getId());
		j.setPickupLocationId(pickup.getId());
		j.setDropoffLocationId(dropoff.getId());
		j.setPickupBy(dropoffBy.minusHours(1));
		j.setDropoffBy(dropoffBy);
		j.setTempMin(2);
		j.setTempMax(8);
		return new JobDAOImpl().insert(j, "dispatcher").job();
	}

	public Job job() throws SQLException {
		return job(LocalDateTime.now().plusHours(2).withNano(0).withSecond(0));
	}
}
