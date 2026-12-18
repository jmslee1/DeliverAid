/*
 * File: DeliverAidModel.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

import deliveraid.model.Client;
import deliveraid.model.CustodyEvent;
import deliveraid.model.DeliverAidException;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;
import deliveraid.model.Location;
import deliveraid.model.RoutePlanner;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

/**
 * Holds the console's data and enforces its rules. Every list is observable, so
 * tables and drop-downs bound to it refresh themselves when it changes.
 * Exception messages are bundle keys, so the controller can show them in the
 * current language.
 *
 * @author James Lee
 */
public class DeliverAidModel {

	/** Error code: a form value is missing or invalid. */
	public static final int INVALID_INPUT = 1;

	/** Error code: the job cannot move to the requested status. */
	public static final int ILLEGAL_MOVE = 2;

	/** Error code: the record is still used by another record. */
	public static final int IN_USE = 3;

	/** Name recorded as the actor for actions taken on the console. */
	public static final String DISPATCHER = "dispatcher";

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

	/** Next ID for a new client. */
	private int nextClientId = 1;

	/** Next ID for a new location. */
	private int nextLocationId = 1;

	/** Next ID for a new driver. */
	private int nextDriverId = 1;

	/** Next ID for a new job; jobs start at 101 so they read as J-101, J-102. */
	private int nextJobId = 101;

	/** Next ID for a new custody event. */
	private int nextEventId = 1;

	// ======================= Lists ======================= //

	/** @return all clients */
	public ObservableList<Client> getClients() {
		return clients;
	}

	/** @return all locations */
	public ObservableList<Location> getLocations() {
		return locations;
	}

	/** @return all drivers */
	public ObservableList<Driver> getDrivers() {
		return drivers;
	}

	/** @return active drivers only; updates as drivers change */
	public ObservableList<Driver> getActiveDrivers() {
		return activeDrivers;
	}

	/** @return all jobs */
	public ObservableList<Job> getJobs() {
		return jobs;
	}

	/** @return jobs not yet delivered; updates as jobs change */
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

	// ======================= Lookups ======================= //

	/**
	 * @param id client ID
	 * @return the client, or null
	 */
	public Client findClient(int id) {
		return clients.stream().filter(c -> c.getId() == id).findFirst().orElse(null);
	}

	/**
	 * @param id location ID
	 * @return the location, or null
	 */
	public Location findLocation(int id) {
		return locations.stream().filter(l -> l.getId() == id).findFirst().orElse(null);
	}

	/**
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
	 * @param id job ID
	 * @return the job, or null
	 */
	public Job findJob(int id) {
		return jobs.stream().filter(j -> j.getId() == id).findFirst().orElse(null);
	}

	// ======================= Save and delete ======================= //

	/**
	 * Adds a client (ID 0) or replaces the client with the same ID.
	 *
	 * @param client the client to save
	 * @throws DeliverAidException if the name or type is missing
	 */
	public void saveClient(Client client) throws DeliverAidException {
		require(!isBlank(client.getName()) && !isBlank(client.getType()), "err.required");
		save(clients, client, Client::getId, () -> client.setId(nextClientId++));
	}

	/**
	 * Deletes a client that has no locations or jobs.
	 *
	 * @param client the client to delete
	 * @throws DeliverAidException if a location or job still uses it
	 */
	public void deleteClient(Client client) throws DeliverAidException {
		boolean used = locations.stream().anyMatch(l -> l.getClientId() == client.getId())
				|| jobs.stream().anyMatch(j -> j.getClientId() == client.getId());
		if (used) {
			throw new DeliverAidException("err.inUse", IN_USE);
		}
		clients.removeIf(c -> c.getId() == client.getId());
	}

	/**
	 * Adds a location (ID 0) or replaces the location with the same ID.
	 *
	 * @param location the location to save
	 * @throws DeliverAidException if the client, label or address is missing, or
	 *                             the coordinates are out of range
	 */
	public void saveLocation(Location location) throws DeliverAidException {
		require(findClient(location.getClientId()) != null && !isBlank(location.getLabel())
				&& !isBlank(location.getAddress()), "err.required");
		require(Math.abs(location.getLat()) <= 90 && Math.abs(location.getLon()) <= 180, "err.coordinates");
		save(locations, location, Location::getId, () -> location.setId(nextLocationId++));
	}

	/**
	 * Deletes a location no job uses.
	 *
	 * @param location the location to delete
	 * @throws DeliverAidException if a job still uses it
	 */
	public void deleteLocation(Location location) throws DeliverAidException {
		int id = location.getId();
		if (jobs.stream().anyMatch(j -> j.getPickupLocationId() == id || j.getDropoffLocationId() == id)) {
			throw new DeliverAidException("err.inUse", IN_USE);
		}
		locations.removeIf(l -> l.getId() == id);
	}

	/**
	 * Adds a driver (ID 0) or replaces the driver with the same ID.
	 *
	 * @param driver the driver to save
	 * @throws DeliverAidException if the name is missing or the PIN is not 4 to 6
	 *                             digits
	 */
	public void saveDriver(Driver driver) throws DeliverAidException {
		require(!isBlank(driver.getName()), "err.required");
		require(driver.getPin() != null && driver.getPin().matches("\\d{4,6}"), "err.pin");
		save(drivers, driver, Driver::getId, () -> driver.setId(nextDriverId++));
	}

	/**
	 * Deletes a driver with no open jobs.
	 *
	 * @param driver the driver to delete
	 * @throws DeliverAidException if the driver has an open job
	 */
	public void deleteDriver(Driver driver) throws DeliverAidException {
		boolean busy = jobs.stream().anyMatch(j -> j.getStatus().isOpen() && j.getDriverId() != null
				&& j.getDriverId() == driver.getId());
		if (busy) {
			throw new DeliverAidException("err.inUse", IN_USE);
		}
		drivers.removeIf(d -> d.getId() == driver.getId());
	}

	/**
	 * Adds a job (ID 0, starts as REQUESTED) or updates the job with the same ID.
	 *
	 * @param job the job to save
	 * @throws DeliverAidException if a field is missing, the temperature range or
	 *                             time window is backwards, or the TDG paperwork
	 *                             expires before the drop-off
	 */
	public void saveJob(Job job) throws DeliverAidException {
		require(findClient(job.getClientId()) != null && findLocation(job.getPickupLocationId()) != null
				&& findLocation(job.getDropoffLocationId()) != null && job.getPickupBy() != null
				&& job.getDropoffBy() != null, "err.required");
		require(job.getPickupLocationId() != job.getDropoffLocationId(), "err.sameLocation");
		require(job.getTempMin() < job.getTempMax(), "err.tempRange");
		require(job.getPickupBy().isBefore(job.getDropoffBy()), "err.window");
		LocalDate tdg = job.getTdgExpiry();
		require(tdg == null || !tdg.isBefore(job.getDropoffBy().toLocalDate()), "err.tdgExpired");

		if (job.getId() == 0) {
			job.setId(nextJobId++);
			job.setStatus(JobStatus.REQUESTED);
			jobs.add(job);
			addEvent(job.getId(), JobStatus.REQUESTED.name(), DISPATCHER, "");
		} else {
			Job existing = findJob(job.getId());
			job.setStatus(existing.getStatus());
			job.setDriverId(existing.getDriverId());
			replace(jobs, job, Job::getId);
		}
	}

	/**
	 * Deletes a job that has not been picked up yet, with its custody trail.
	 *
	 * @param job the job to delete
	 * @throws DeliverAidException if the job is picked up or delivered
	 */
	public void deleteJob(Job job) throws DeliverAidException {
		JobStatus s = job.getStatus();
		if (s == JobStatus.PICKED_UP || s == JobStatus.DELIVERED) {
			throw new DeliverAidException("err.inUse", IN_USE);
		}
		jobs.removeIf(j -> j.getId() == job.getId());
		custody.remove(job.getId());
	}

	// ======================= Dispatch actions ======================= //

	/**
	 * Assigns a driver to a job. A job already ASSIGNED can be given to another
	 * driver; otherwise the job must be allowed to move to ASSIGNED.
	 *
	 * @param jobId  the job
	 * @param driver the driver
	 * @param actor  who made the change
	 * @throws DeliverAidException if the driver is inactive or the job cannot be
	 *                             assigned
	 */
	public void assign(int jobId, Driver driver, String actor) throws DeliverAidException {
		Job job = findJob(jobId);
		require(job != null && driver != null, "err.selectJobAndDriver");
		require(driver.isActive(), "err.inactiveDriver");
		if (job.getStatus() != JobStatus.ASSIGNED && !job.getStatus().canMoveTo(JobStatus.ASSIGNED)) {
			throw new DeliverAidException("err.illegalMove", ILLEGAL_MOVE);
		}
		job.setDriverId(driver.getId());
		job.setStatus(JobStatus.ASSIGNED);
		replace(jobs, job, Job::getId);
		addEvent(jobId, JobStatus.ASSIGNED.name(), actor, driver.getName());
	}

	/**
	 * Moves a job to a new status and records it in the custody trail.
	 *
	 * @param jobId the job
	 * @param next  the new status
	 * @param actor who made the change
	 * @param note  optional note, e.g. what the problem was
	 * @throws DeliverAidException if the move is not allowed
	 */
	public void advance(int jobId, JobStatus next, String actor, String note) throws DeliverAidException {
		Job job = findJob(jobId);
		require(job != null, "err.selectJob");
		if (!job.getStatus().canMoveTo(next)) {
			throw new DeliverAidException("err.illegalMove", ILLEGAL_MOVE);
		}
		job.setStatus(next);
		replace(jobs, job, Job::getId);
		addEvent(jobId, next.name(), actor, note == null ? "" : note);
	}

	// ======================= Helpers for the dispatcher ======================= //

	/**
	 * Suggests the active driver with the fewest open jobs.
	 *
	 * @return the suggested driver, or null if no driver is active
	 */
	public Driver suggestDriver() {
		return activeDrivers.stream().min(Comparator.comparingLong(this::openJobCount)).orElse(null);
	}

	/**
	 * Returns open jobs whose next deadline is within the given number of minutes
	 * (or already past): the pickup time for jobs not yet picked up, the drop-off
	 * time for jobs in transit.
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

	/**
	 * Counts a driver's jobs that are assigned or in transit.
	 *
	 * @param driver the driver
	 * @return the number of open jobs
	 */
	private long openJobCount(Driver driver) {
		return jobs.stream().filter(j -> j.getDriverId() != null && j.getDriverId() == driver.getId())
				.filter(j -> j.getStatus() == JobStatus.ASSIGNED || j.getStatus() == JobStatus.PICKED_UP)
				.count();
	}

	// ======================= Sample data ======================= //

	/**
	 * Fills the model with a few Ottawa clients, locations, drivers and jobs so
	 * the console can be tried straight away.
	 */
	public void loadSampleData() {
		try {
			Client clinic = client("Clinic A", "Clinic", "613-555-0101");
			Client lab = client("Main lab", "Lab", "613-555-0102");
			Client pharmacy = client("Rideau Pharmacy", "Pharmacy", "613-555-0103");

			Location clinicDoor = location(clinic, "Clinic A front desk", "123 Main St", "K1S 1A1", 45.4072, -75.6880);
			Location labDock = location(lab, "Main lab receiving", "45 King Rd", "K1H 8L6", 45.4010, -75.6510);
			Location pharmacyCounter = location(pharmacy, "Pharmacy counter", "10 Rideau St", "K1N 5W8", 45.4265, -75.6920);
			Location clinicB = location(clinic, "Clinic A west wing", "200 Main St", "K1S 1B2", 45.4050, -75.6905);

			driver("Driver 1", "1111", true);
			driver("Driver 2", "2222", true);
			driver("Driver 3", "3333", false);

			LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
			job(clinic, clinicDoor, labDock, now.plusMinutes(20), now.plusMinutes(90));
			job(pharmacy, pharmacyCounter, clinicB, now.plusHours(2), now.plusHours(3));
			job(lab, labDock, clinicDoor, now.plusHours(4), now.plusHours(5));
		} catch (DeliverAidException e) {
			System.err.println("Sample data rejected: " + e.getMessage());
		}
	}

	private Client client(String name, String type, String phone) throws DeliverAidException {
		Client c = new Client();
		c.setName(name);
		c.setType(type);
		c.setPhone(phone);
		saveClient(c);
		return c;
	}

	private Location location(Client client, String label, String address, String postal, double lat,
			double lon) throws DeliverAidException {
		Location l = new Location();
		l.setClientId(client.getId());
		l.setLabel(label);
		l.setAddress(address);
		l.setPostalCode(postal);
		l.setLat(lat);
		l.setLon(lon);
		saveLocation(l);
		return l;
	}

	private void driver(String name, String pin, boolean active) throws DeliverAidException {
		Driver d = new Driver();
		d.setName(name);
		d.setPin(pin);
		d.setActive(active);
		saveDriver(d);
	}

	private void job(Client client, Location pickup, Location dropoff, LocalDateTime pickupBy,
			LocalDateTime dropoffBy) throws DeliverAidException {
		Job j = new Job();
		j.setClientId(client.getId());
		j.setPickupLocationId(pickup.getId());
		j.setDropoffLocationId(dropoff.getId());
		j.setPickupBy(pickupBy);
		j.setDropoffBy(dropoffBy);
		j.setTempMin(2);
		j.setTempMax(8);
		saveJob(j);
	}

	// ======================= Internal ======================= //

	/**
	 * Adds a new record to a list, or replaces the record with the same ID.
	 *
	 * @param <T>    record type
	 * @param list   the list
	 * @param record the record
	 * @param id     reads a record's ID
	 * @param newId  gives a new record its ID
	 */
	private <T> void save(ObservableList<T> list, T record, ToIntFunction<T> id, Runnable newId) {
		if (id.applyAsInt(record) == 0) {
			newId.run();
			list.add(record);
		} else {
			replace(list, record, id);
		}
	}

	/**
	 * Replaces the record with the same ID. Replacing, rather than changing fields
	 * in place, makes the list report a change, so bound tables, drop-downs and
	 * filtered lists refresh.
	 *
	 * @param <T>    record type
	 * @param list   the list
	 * @param record the new version of the record
	 * @param id     reads a record's ID
	 */
	private <T> void replace(ObservableList<T> list, T record, ToIntFunction<T> id) {
		int target = id.applyAsInt(record);
		for (int i = 0; i < list.size(); i++) {
			if (id.applyAsInt(list.get(i)) == target) {
				list.set(i, record);
				return;
			}
		}
	}

	/**
	 * Adds an event to a job's custody trail, stamped with the current time.
	 *
	 * @param jobId the job
	 * @param type  what happened, e.g. "PICKED_UP"
	 * @param actor who did it
	 * @param note  extra detail, may be empty
	 */
	private void addEvent(int jobId, String type, String actor, String note) {
		CustodyEvent e = new CustodyEvent();
		e.setId(nextEventId++);
		e.setJobId(jobId);
		e.setType(type);
		e.setTime(LocalDateTime.now().withNano(0));
		e.setActor(actor);
		e.setNote(note);
		getCustody(jobId).add(e);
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

	/**
	 * @param s text, may be null
	 * @return true if the text is null or only spaces
	 */
	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}
