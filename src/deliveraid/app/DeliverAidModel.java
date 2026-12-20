/*
 * File: DeliverAidModel.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import deliveraid.dao.ClientDAO;
import deliveraid.dao.ClientDAOImpl;
import deliveraid.dao.CustodyEventDAO;
import deliveraid.dao.CustodyEventDAOImpl;
import deliveraid.dao.DriverDAO;
import deliveraid.dao.DriverDAOImpl;
import deliveraid.dao.DriverScore;
import deliveraid.dao.JobDAO;
import deliveraid.dao.JobDAOImpl;
import deliveraid.dao.LocationDAO;
import deliveraid.dao.LocationDAOImpl;
import deliveraid.dao.TempReadingDAO;
import deliveraid.dao.TempReadingDAOImpl;
import deliveraid.dao.Transition;
import deliveraid.model.Client;
import deliveraid.model.CustodyEvent;
import deliveraid.model.DeliverAidException;
import deliveraid.model.DriverMatcher;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;
import deliveraid.model.Location;
import deliveraid.model.RoutePlanner;
import deliveraid.model.TempReading;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

/**
 * Holds the console's data and enforces its rules. Records are stored in the
 * database through the DAOs; the observable lists mirror the database so tables
 * and drop-downs bound to them refresh themselves.
 * <p>
 * Methods come in two kinds. <b>Database methods</b> ({@code load...},
 * {@code store...}, {@code remove...}) check the rules, talk to the database and
 * return what changed; they run on a background thread and never touch the
 * lists. <b>List methods</b> ({@code apply...}, {@code put...}, {@code drop...})
 * update the lists with that result; they run on the JavaFX thread.
 * Exception messages are bundle keys, so the controller can show them in the
 * current language.
 *
 * @author James Lee
 */
public class DeliverAidModel {

	/** Error code: a form value is missing or invalid. */
	public static final int INVALID_INPUT = 1;

	/** Error code: the record is still used by another record. */
	public static final int IN_USE = 3;

	/** Name recorded as the actor for actions taken on the console. */
	public static final String DISPATCHER = "dispatcher";

	/**
	 * Everything read from the database at start-up.
	 *
	 * @param clients   all clients
	 * @param locations all locations
	 * @param drivers   all drivers
	 * @param jobs      all jobs
	 * @param events    all custody events, oldest first
	 */
	public record Snapshot(List<Client> clients, List<Location> locations, List<Driver> drivers, List<Job> jobs,
			List<CustodyEvent> events) {
	}

	// --- Data access --- //

	/** Stores clients. */
	private final ClientDAO clientDao = new ClientDAOImpl();

	/** Stores locations. */
	private final LocationDAO locationDao = new LocationDAOImpl();

	/** Stores drivers. */
	private final DriverDAO driverDao = new DriverDAOImpl();

	/** Stores jobs and their status changes. */
	private final JobDAO jobDao = new JobDAOImpl();

	/** Reads custody events. */
	private final CustodyEventDAO eventDao = new CustodyEventDAOImpl();

	/** Reads temperature readings. */
	private final TempReadingDAO readingDao = new TempReadingDAOImpl();

	// --- Lists shown on screen --- //

	/** All clients. */
	private final ObservableList<Client> clients = FXCollections.observableArrayList();

	/** All locations. */
	private final ObservableList<Location> locations = FXCollections.observableArrayList();

	/** All drivers. */
	private final ObservableList<Driver> drivers = FXCollections.observableArrayList();

	/** All jobs. */
	private final ObservableList<Job> jobs = FXCollections.observableArrayList();

	/** Drivers who can be assigned: a live view of drivers that are active. */
	private final FilteredList<Driver> activeDrivers = new FilteredList<>(drivers, Driver::isActive);

	/** Jobs still needing attention: a live view of jobs not yet delivered. */
	private final FilteredList<Job> openJobs = new FilteredList<>(jobs, j -> j.getStatus().isOpen());

	/** Each job's custody events, oldest first, by job ID. */
	private final Map<Integer, ObservableList<CustodyEvent>> custody = new HashMap<>();

	// ======================= Lists ======================= //

	/**
	 * Creates an empty model. {@link #loadAll()} then reads the data on a
	 * background thread, and {@link #apply} shows it.
	 */
	public DeliverAidModel() {
	}

	/**
	 * Returns all clients.
	 *
	 * @return all clients
	 */
	public ObservableList<Client> getClients() {
		return clients;
	}

	/**
	 * Returns all locations.
	 *
	 * @return all locations
	 */
	public ObservableList<Location> getLocations() {
		return locations;
	}

	/**
	 * Returns all drivers.
	 *
	 * @return all drivers
	 */
	public ObservableList<Driver> getDrivers() {
		return drivers;
	}

	/**
	 * Returns active drivers only; updates as drivers change.
	 *
	 * @return active drivers only; updates as drivers change
	 */
	public ObservableList<Driver> getActiveDrivers() {
		return activeDrivers;
	}

	/**
	 * Returns all jobs.
	 *
	 * @return all jobs
	 */
	public ObservableList<Job> getJobs() {
		return jobs;
	}

	/**
	 * Returns jobs not yet delivered; updates as jobs change.
	 *
	 * @return jobs not yet delivered; updates as jobs change
	 */
	public ObservableList<Job> getOpenJobs() {
		return openJobs;
	}

	/**
	 * Returns a job's custody trail.
	 *
	 * @param jobId the job
	 * @return its events, oldest first; empty if it has none
	 */
	public ObservableList<CustodyEvent> getCustody(int jobId) {
		return custody.computeIfAbsent(jobId, id -> FXCollections.observableArrayList());
	}

	// ======================= Lookups (JavaFX thread) ======================= //

	/**
	 * Returns the client, or null.
	 *
	 * @param id client ID
	 * @return the client, or null
	 */
	public Client findClient(int id) {
		return clients.stream().filter(c -> c.getId() == id).findFirst().orElse(null);
	}

	/**
	 * Returns the location, or null.
	 *
	 * @param id location ID
	 * @return the location, or null
	 */
	public Location findLocation(int id) {
		return locations.stream().filter(l -> l.getId() == id).findFirst().orElse(null);
	}

	/**
	 * Returns the driver, or null.
	 *
	 * @param id driver ID, may be null
	 * @return the driver, or null
	 */
	public Driver findDriver(Integer id) {
		if (id == null) {
			return null;
		}
		return drivers.stream().filter(d -> d.getId() == id).findFirst().orElse(null);
	}

	/**
	 * Returns the job, or null.
	 *
	 * @param id job ID
	 * @return the job, or null
	 */
	public Job findJob(int id) {
		return jobs.stream().filter(j -> j.getId() == id).findFirst().orElse(null);
	}

	// ======================= Start-up ======================= //

	/**
	 * Reads every record from the database. If the database is empty, sample data
	 * is stored first. Background thread.
	 *
	 * @return everything read
	 * @throws SQLException if the database fails
	 */
	public Snapshot loadAll() throws SQLException {
		if (clientDao.findAll().isEmpty() && driverDao.findAll().isEmpty()) {
			storeSampleData();
		}
		return new Snapshot(clientDao.findAll(), locationDao.findAll(), driverDao.findAll(), jobDao.findAll(),
				eventDao.findAll());
	}

	/**
	 * Fills the lists from a snapshot. JavaFX thread.
	 *
	 * @param s what was read from the database
	 */
	public void apply(Snapshot s) {
		clients.setAll(s.clients());
		locations.setAll(s.locations());
		drivers.setAll(s.drivers());
		jobs.setAll(s.jobs());
		custody.clear();
		for (CustodyEvent e : s.events()) {
			getCustody(e.getJobId()).add(e);
		}
	}

	// ======================= Clients ======================= //

	/**
	 * Checks and stores a client: inserts it if its ID is 0, otherwise updates it.
	 * Background thread.
	 *
	 * @param c the client
	 * @return the stored client, with its ID
	 * @throws DeliverAidException if the name or type is missing
	 * @throws SQLException        if the database fails
	 */
	public Client storeClient(Client c) throws DeliverAidException, SQLException {
		require(!isBlank(c.getName()) && !isBlank(c.getType()), "err.required");
		if (c.getId() == 0) {
			return clientDao.insert(c);
		}
		clientDao.update(c);
		return c;
	}

	/**
	 * Deletes a client that has no locations or jobs. Background thread.
	 *
	 * @param c the client
	 * @throws DeliverAidException if a location or job still uses it
	 * @throws SQLException        if the database fails
	 */
	public void removeClient(Client c) throws DeliverAidException, SQLException {
		if (locationDao.countForClient(c.getId()) > 0 || jobDao.countForClient(c.getId()) > 0) {
			throw new DeliverAidException("err.inUse", IN_USE);
		}
		clientDao.delete(c.getId());
	}

	/**
	 * Put client.
	 *
	 * @param c a stored client to add or replace in the list. JavaFX thread.
	 */
	public void putClient(Client c) {
		put(clients, c, c.getId(), Client::getId);
	}

	/**
	 * Drop client.
	 *
	 * @param id a deleted client to remove from the list. JavaFX thread.
	 */
	public void dropClient(int id) {
		clients.removeIf(c -> c.getId() == id);
	}

	// ======================= Locations ======================= //

	/**
	 * Checks and stores a location. Background thread.
	 *
	 * @param l the location
	 * @return the stored location, with its ID
	 * @throws DeliverAidException if a field is missing or the coordinates are out
	 *                             of range
	 * @throws SQLException        if the database fails
	 */
	public Location storeLocation(Location l) throws DeliverAidException, SQLException {
		require(l.getClientId() > 0 && !isBlank(l.getLabel()) && !isBlank(l.getAddress()), "err.required");
		require(Math.abs(l.getLat()) <= 90 && Math.abs(l.getLon()) <= 180, "err.coordinates");
		if (l.getId() == 0) {
			return locationDao.insert(l);
		}
		locationDao.update(l);
		return l;
	}

	/**
	 * Deletes a location no job uses. Background thread.
	 *
	 * @param l the location
	 * @throws DeliverAidException if a job still uses it
	 * @throws SQLException        if the database fails
	 */
	public void removeLocation(Location l) throws DeliverAidException, SQLException {
		if (jobDao.countForLocation(l.getId()) > 0) {
			throw new DeliverAidException("err.inUse", IN_USE);
		}
		locationDao.delete(l.getId());
	}

	/**
	 * Put location.
	 *
	 * @param l a stored location to add or replace in the list. JavaFX thread.
	 */
	public void putLocation(Location l) {
		put(locations, l, l.getId(), Location::getId);
	}

	/**
	 * Drop location.
	 *
	 * @param id a deleted location to remove from the list. JavaFX thread.
	 */
	public void dropLocation(int id) {
		locations.removeIf(l -> l.getId() == id);
	}

	// ======================= Drivers ======================= //

	/**
	 * Checks and stores a driver. Background thread.
	 *
	 * @param d the driver
	 * @return the stored driver, with its ID
	 * @throws DeliverAidException if the name is missing or the PIN is not 4 to 6
	 *                             digits
	 * @throws SQLException        if the database fails
	 */
	public Driver storeDriver(Driver d) throws DeliverAidException, SQLException {
		require(!isBlank(d.getName()), "err.required");
		require(d.getPin() != null && d.getPin().matches("\\d{4,6}"), "err.pin");
		if (d.getId() == 0) {
			return driverDao.insert(d);
		}
		driverDao.update(d);
		return d;
	}

	/**
	 * Deletes a driver with no open jobs. Background thread.
	 *
	 * @param d the driver
	 * @throws DeliverAidException if the driver has an open job
	 * @throws SQLException        if the database fails, e.g. the driver appears
	 *                             in a delivered job's history
	 */
	public void removeDriver(Driver d) throws DeliverAidException, SQLException {
		if (jobDao.countOpenForDriver(d.getId()) > 0) {
			throw new DeliverAidException("err.inUse", IN_USE);
		}
		driverDao.delete(d.getId());
	}

	/**
	 * Put driver.
	 *
	 * @param d a stored driver to add or replace in the list. JavaFX thread.
	 */
	public void putDriver(Driver d) {
		put(drivers, d, d.getId(), Driver::getId);
	}

	/**
	 * Drop driver.
	 *
	 * @param id a deleted driver to remove from the list. JavaFX thread.
	 */
	public void dropDriver(int id) {
		drivers.removeIf(d -> d.getId() == id);
	}

	// ======================= Jobs ======================= //

	/**
	 * Checks and stores a job. A new job is inserted as REQUESTED with its first
	 * custody event; an existing job has only its editable fields updated.
	 * Background thread.
	 *
	 * @param j the job
	 * @return the stored job, and its REQUESTED event if it is new (otherwise a
	 *         null event)
	 * @throws DeliverAidException if a field is missing, the temperature range or
	 *                             time window is backwards, or the TDG paperwork
	 *                             expires before the drop-off
	 * @throws SQLException        if the database fails
	 */
	public Transition storeJob(Job j) throws DeliverAidException, SQLException {
		require(j.getClientId() > 0 && j.getPickupLocationId() > 0 && j.getDropoffLocationId() > 0
				&& j.getPickupBy() != null && j.getDropoffBy() != null, "err.required");
		require(j.getPickupLocationId() != j.getDropoffLocationId(), "err.sameLocation");
		require(j.getTempMin() < j.getTempMax(), "err.tempRange");
		require(j.getPickupBy().isBefore(j.getDropoffBy()), "err.window");
		LocalDate tdg = j.getTdgExpiry();
		require(tdg == null || !tdg.isBefore(j.getDropoffBy().toLocalDate()), "err.tdgExpired");

		if (j.getId() == 0) {
			return jobDao.insert(j, DISPATCHER);
		}
		return new Transition(jobDao.update(j), null);
	}

	/**
	 * Deletes a job not yet picked up, with its custody trail. Background thread.
	 *
	 * @param j the job
	 * @throws DeliverAidException if the job is picked up or delivered
	 * @throws SQLException        if the database fails
	 */
	public void removeJob(Job j) throws DeliverAidException, SQLException {
		if (j.getStatus() == JobStatus.PICKED_UP || j.getStatus() == JobStatus.DELIVERED) {
			throw new DeliverAidException("err.inUse", IN_USE);
		}
		jobDao.delete(j.getId());
	}

	/**
	 * Drop job.
	 *
	 * @param id a deleted job to remove from the list. JavaFX thread.
	 */
	public void dropJob(int id) {
		jobs.removeIf(j -> j.getId() == id);
		custody.remove(id);
	}

	// ======================= Dispatch ======================= //

	/**
	 * Assigns a driver to a job. Background thread.
	 *
	 * @param jobId  the job
	 * @param driver the driver
	 * @return the updated job and its ASSIGNED event
	 * @throws DeliverAidException if the driver is inactive or the job cannot be
	 *                             assigned
	 * @throws SQLException        if the database fails
	 */
	public Transition storeAssign(int jobId, Driver driver) throws DeliverAidException, SQLException {
		require(driver.isActive(), "err.inactiveDriver");
		return jobDao.advance(jobId, JobStatus.ASSIGNED, driver.getId(), DISPATCHER, driver.getName());
	}

	/**
	 * Moves a job to a new status. Background thread.
	 *
	 * @param jobId the job
	 * @param next  the new status
	 * @param actor who made the change
	 * @param note  optional note for the custody trail
	 * @return the updated job and its event
	 * @throws DeliverAidException if the move is not allowed
	 * @throws SQLException        if the database fails
	 */
	public Transition storeAdvance(int jobId, JobStatus next, String actor, String note)
			throws DeliverAidException, SQLException {
		return jobDao.advance(jobId, next, null, actor, note);
	}

	/**
	 * Puts a stored job, and its new custody event if any, into the lists.
	 * JavaFX thread.
	 *
	 * @param t the stored job and event
	 */
	public void applyTransition(Transition t) {
		Job job = t.job();
		put(jobs, job, job.getId(), Job::getId);
		if (t.event() != null) {
			getCustody(job.getId()).add(t.event());
		}
	}

	/**
	 * Reads a job's latest temperature reading. Background thread.
	 *
	 * @param jobId the job
	 * @return the reading, or null if it has none
	 * @throws SQLException if the database fails
	 */
	public TempReading loadLatestReading(int jobId) throws SQLException {
		return readingDao.latestForJob(jobId);
	}

	/**
	 * Ranks drivers by on-time deliveries. Background thread.
	 *
	 * @return the ranking, best first
	 * @throws SQLException if the database fails
	 */
	public List<DriverScore> loadRanking() throws SQLException {
		return jobDao.onTimeRanking();
	}

	// ======================= Helpers (JavaFX thread) ======================= //

	/**
	 * Suggests the nearest available driver for a job (see {@link DriverMatcher}).
	 * JavaFX thread.
	 *
	 * @param job the job to assign, or null to pick the least busy driver
	 * @return the suggested driver, or null if no driver is active
	 */
	public Driver suggestDriver(Job job) {
		List<Job> assigned = jobs.stream()
				.filter(j -> j.getStatus() == JobStatus.ASSIGNED || j.getStatus() == JobStatus.PICKED_UP).toList();
		return DriverMatcher.suggest(job, activeDrivers, assigned, this::findLocation);
	}

	/**
	 * Finds a saved location near a postal code, for when an address cannot be
	 * looked up: first one with the same postal code, then one in the same
	 * forward sortation area (the first three characters, e.g. K1N). JavaFX
	 * thread.
	 *
	 * @param postalCode the postal code, in any case and spacing
	 * @return a location with a similar postal code, or null if there is none
	 */
	public Location findSimilarLocation(String postalCode) {
		String code = normalize(postalCode);
		if (code.length() < 3) {
			return null;
		}
		Location sameArea = null;
		for (Location l : locations) {
			String other = normalize(l.getPostalCode());
			if (other.equals(code)) {
				return l;
			}
			if (sameArea == null && other.length() >= 3 && other.startsWith(code.substring(0, 3))) {
				sameArea = l;
			}
		}
		return sameArea;
	}

	private static String normalize(String postalCode) {
		return postalCode == null ? "" : postalCode.replace(" ", "").toUpperCase();
	}

	/**
	 * Returns open jobs whose next deadline is within the given number of minutes
	 * (or already past).
	 *
	 * @param now     the current time
	 * @param minutes how far ahead to look
	 * @return the at-risk jobs
	 */
	public List<Job> atRiskJobs(LocalDateTime now, int minutes) {
		LocalDateTime limit = now.plusMinutes(minutes);
		List<Job> result = new ArrayList<>();
		for (Job job : openJobs) {
			LocalDateTime deadline = job.getStatus() == JobStatus.PICKED_UP ? job.getDropoffBy() : job.getPickupBy();
			if (deadline != null && deadline.isBefore(limit)) {
				result.add(job);
			}
		}
		return result;
	}

	/**
	 * Orders a driver's open stops into a route.
	 *
	 * @param driverId the driver
	 * @return the stops in visiting order
	 */
	public List<RoutePlanner.Stop> routeFor(int driverId) {
		List<Job> driverJobs = jobs.stream()
				.filter(j -> j.getDriverId() != null && j.getDriverId() == driverId)
				.filter(j -> j.getStatus() == JobStatus.ASSIGNED || j.getStatus() == JobStatus.PICKED_UP)
				.toList();
		return RoutePlanner.order(driverJobs, this::findLocation);
	}

	// ======================= Sample data ======================= //

	/**
	 * Stores a few Ottawa clients, locations, drivers and jobs in an empty
	 * database. Background thread.
	 *
	 * @throws SQLException if the database fails
	 */
	private void storeSampleData() throws SQLException {
		try {
			Client clinic = storeClient(client("Clinic A", "Clinic", "613-555-0101"));
			Client lab = storeClient(client("Main lab", "Lab", "613-555-0102"));
			Client pharmacy = storeClient(client("Rideau Pharmacy", "Pharmacy", "613-555-0103"));

			Location clinicDoor = storeLocation(location(clinic, "Clinic A front desk", "123 Main St", "K1S 1A1",
					45.4072, -75.6880));
			Location labDock = storeLocation(location(lab, "Main lab receiving", "45 King Rd", "K1H 8L6",
					45.4010, -75.6510));
			Location pharmacyCounter = storeLocation(location(pharmacy, "Pharmacy counter", "10 Rideau St",
					"K1N 5W8", 45.4265, -75.6920));
			Location clinicB = storeLocation(location(clinic, "Clinic A west wing", "200 Main St", "K1S 1B2",
					45.4050, -75.6905));

			storeDriver(driver("Driver 1", "1111", true));
			storeDriver(driver("Driver 2", "2222", true));
			storeDriver(driver("Driver 3", "3333", false));

			LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
			storeJob(job(clinic, clinicDoor, labDock, now.plusMinutes(20), now.plusMinutes(90)));
			storeJob(job(pharmacy, pharmacyCounter, clinicB, now.plusHours(2), now.plusHours(3)));
			storeJob(job(lab, labDock, clinicDoor, now.plusHours(4), now.plusHours(5)));
		} catch (DeliverAidException e) {
			System.err.println("Sample data rejected: " + e.getMessage());
		}
	}

	private static Client client(String name, String type, String phone) {
		Client c = new Client();
		c.setName(name);
		c.setType(type);
		c.setPhone(phone);
		return c;
	}

	private static Location location(Client client, String label, String address, String postal, double lat,
			double lon) {
		Location l = new Location();
		l.setClientId(client.getId());
		l.setLabel(label);
		l.setAddress(address);
		l.setPostalCode(postal);
		l.setLat(lat);
		l.setLon(lon);
		return l;
	}

	private static Driver driver(String name, String pin, boolean active) {
		Driver d = new Driver();
		d.setName(name);
		d.setPin(pin);
		d.setActive(active);
		return d;
	}

	private static Job job(Client client, Location pickup, Location dropoff, LocalDateTime pickupBy,
			LocalDateTime dropoffBy) {
		Job j = new Job();
		j.setClientId(client.getId());
		j.setPickupLocationId(pickup.getId());
		j.setDropoffLocationId(dropoff.getId());
		j.setPickupBy(pickupBy);
		j.setDropoffBy(dropoffBy);
		j.setTempMin(2);
		j.setTempMax(8);
		return j;
	}

	// ======================= Internal ======================= //

	/**
	 * Adds a record to a list, or replaces the record with the same ID.
	 * Replacing, rather than changing fields in place, makes the list report a
	 * change, so bound tables, drop-downs and filtered lists refresh.
	 *
	 * @param <T>    record type
	 * @param list   the list
	 * @param record the record
	 * @param id     the record's ID
	 * @param idOf   reads a list item's ID
	 */
	private <T> void put(ObservableList<T> list, T record, int id, java.util.function.ToIntFunction<T> idOf) {
		for (int i = 0; i < list.size(); i++) {
			if (idOf.applyAsInt(list.get(i)) == id) {
				list.set(i, record);
				return;
			}
		}
		list.add(record);
	}

	/**
	 * Throws an invalid-input exception unless the condition holds.
	 *
	 * @param condition what must be true
	 * @param key       bundle key of the error message
	 * @throws DeliverAidException if the condition is false
	 */
	private static void require(boolean condition, String key) throws DeliverAidException {
		if (!condition) {
			throw new DeliverAidException(key, INVALID_INPUT);
		}
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}
