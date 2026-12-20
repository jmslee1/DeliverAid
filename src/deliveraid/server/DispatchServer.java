/*
 * File: DispatchServer.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import deliveraid.dao.DriverDAO;
import deliveraid.dao.DriverDAOImpl;
import deliveraid.dao.JobDAO;
import deliveraid.dao.JobDAOImpl;
import deliveraid.dao.LocationDAO;
import deliveraid.dao.LocationDAOImpl;
import deliveraid.dao.Transition;
import deliveraid.model.DeliverAidException;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;
import deliveraid.model.Location;
import deliveraid.model.TempReading;

/**
 * The server driver apps connect to. It accepts TCP connections on one thread
 * and gives each connection its own {@link ClientHandler} thread from a pool;
 * it receives UDP temperature readings on a {@link TelemetrySource} thread
 * (blocking or non-blocking, see {@link #TELEMETRY_PROPERTY}) and passes them
 * to a {@link TelemetryProcessor}.
 * <p>
 * The dispatch console uses {@link #pushJob} to send assignments to drivers as
 * they happen, and a {@link DispatchListener} to hear what drivers do.
 *
 * @author James Lee
 */
public class DispatchServer {

	/**
	 * System property that picks the UDP receiver: "nio" for the non-blocking
	 * DatagramChannel and Selector version; anything else, or unset, for the
	 * blocking DatagramSocket version.
	 */
	public static final String TELEMETRY_PROPERTY = "deliveraid.telemetry";

	/** Error code: the job is not this driver's. */
	public static final int NOT_YOURS = 5;

	/** The statuses a driver may move a job to; the rest are the dispatcher's. */
	private static final Set<JobStatus> DRIVER_MOVES = EnumSet.of(JobStatus.PICKED_UP, JobStatus.DELIVERED,
			JobStatus.EXCEPTION);

	private final int port;
	private final int telemetryPort;
	private final DriverDAO driverDao;
	private final JobDAO jobDao;
	private final LocationDAO locationDao;
	private final TelemetryProcessor telemetry;

	/** Messages sent to driver apps, in English. */
	private final ResourceBundle text = ResourceBundle.getBundle("messages", Locale.ENGLISH);

	/** Connected drivers by driver ID. Read and changed by many threads. */
	private final Map<Integer, ClientHandler> online = new ConcurrentHashMap<>();

	/** Told about logins, logouts and job changes. */
	private final List<DispatchListener> listeners = new CopyOnWriteArrayList<>();

	private ServerSocket serverSocket;
	private ExecutorService clients;
	private TelemetrySource receiver;
	private volatile boolean running;

	/** Creates a server on the standard ports, using the application database. */
	public DispatchServer() {
		this(Protocol.PORT, Protocol.TELEMETRY_PORT, new DriverDAOImpl(), new JobDAOImpl(), new LocationDAOImpl(),
				new TelemetryProcessor());
	}

	/**
	 * Creates a server with chosen ports and data sources.
	 *
	 * @param port          TCP port, or 0 for any free port
	 * @param telemetryPort UDP port, or 0 for any free port
	 * @param driverDao     checks logins
	 * @param jobDao        reads and changes jobs
	 * @param locationDao   names the places on each job
	 * @param telemetry     stores readings
	 */
	public DispatchServer(int port, int telemetryPort, DriverDAO driverDao, JobDAO jobDao, LocationDAO locationDao,
			TelemetryProcessor telemetry) {
		this.port = port;
		this.telemetryPort = telemetryPort;
		this.driverDao = driverDao;
		this.jobDao = jobDao;
		this.locationDao = locationDao;
		this.telemetry = telemetry;
		telemetry.addListener(new TelemetryListener() {
			@Override
			public void onReading(TempReading reading) {
				// Only excursions are sent to the driver.
			}

			@Override
			public void onExcursion(Job job, TempReading reading) {
				alertDriver(job, reading);
			}
		});
	}

	/**
	 * Adds a listener.
	 *
	 * @param listener to be told about logins, logouts and job changes
	 */
	public void addListener(DispatchListener listener) {
		listeners.add(listener);
	}

	/**
	 * Returns the processor that stores this server's readings.
	 *
	 * @return the processor that stores this server's readings
	 */
	public TelemetryProcessor getTelemetry() {
		return telemetry;
	}

	/**
	 * Opens both ports and starts the accept, telemetry and connection threads.
	 *
	 * @throws IOException if a port cannot be opened, e.g. it is already in use
	 */
	public synchronized void start() throws IOException {
		if (running) {
			return;
		}
		serverSocket = new ServerSocket(port);
		try {
			receiver = "nio".equalsIgnoreCase(System.getProperty(TELEMETRY_PROPERTY))
					? new NioTelemetryReceiver(telemetryPort, this::acceptReading)
					: new TelemetryReceiver(telemetryPort, this::acceptReading);
		} catch (IOException e) {
			serverSocket.close();
			throw e;
		}
		AtomicInteger count = new AtomicInteger();
		clients = Executors.newCachedThreadPool(r -> {
			Thread t = new Thread(r, "driver-connection-" + count.incrementAndGet());
			t.setDaemon(true);
			return t;
		});
		running = true;
		telemetry.start();
		receiver.start();
		Thread acceptor = new Thread(this::acceptConnections, "dispatch-accept");
		acceptor.setDaemon(true);
		acceptor.start();
	}

	/**
	 * Closes both ports, disconnects every driver and stops the threads, after
	 * storing readings already received.
	 *
	 * @throws InterruptedException if interrupted while waiting
	 */
	public synchronized void stop() throws InterruptedException {
		if (!running) {
			return;
		}
		running = false;
		try {
			serverSocket.close();
		} catch (IOException e) {
			// Already closed.
		}
		for (ClientHandler h : online.values()) {
			h.close();
		}
		clients.shutdownNow();
		receiver.shutdown();
		receiver.join(1000);
		telemetry.stop(2000);
	}

	/**
	 * Returns the TCP port actually opened.
	 *
	 * @return the TCP port actually opened
	 */
	public int getPort() {
		return serverSocket.getLocalPort();
	}

	/**
	 * Returns the UDP port actually opened.
	 *
	 * @return the UDP port actually opened
	 */
	public int getTelemetryPort() {
		return receiver.getPort();
	}

	/**
	 * Returns true if the driver is logged in now.
	 *
	 * @param driverId the driver
	 * @return true if the driver is logged in now
	 */
	public boolean isOnline(int driverId) {
		return online.containsKey(driverId);
	}

	/**
	 * Tells drivers about a job the dispatcher just changed: the new driver gets
	 * the job, or loses it once it is delivered, and a previous driver loses it.
	 * Drivers who are not logged in get it at their next login.
	 *
	 * @param job              the job as now stored
	 * @param previousDriverId the driver before the change, or null
	 * @throws SQLException if the job's places cannot be read
	 */
	public void pushJob(Job job, Integer previousDriverId) throws SQLException {
		if (previousDriverId != null && !previousDriverId.equals(job.getDriverId())) {
			send(previousDriverId, Protocol.line(Protocol.REMOVE, job.getId()));
		}
		if (job.getDriverId() != null) {
			send(job.getDriverId(), job.getStatus().isOpen() ? jobLine(job)
					: Protocol.line(Protocol.REMOVE, job.getId()));
		}
	}

	/**
	 * Tells a driver that a job was deleted.
	 *
	 * @param jobId    the deleted job
	 * @param driverId its driver, or null
	 */
	public void removeJob(int jobId, Integer driverId) {
		if (driverId != null) {
			send(driverId, Protocol.line(Protocol.REMOVE, jobId));
		}
	}

	/**
	 * Warns a job's driver that a reading was out of range.
	 *
	 * @param job     the job
	 * @param reading the reading
	 */
	public void alertDriver(Job job, TempReading reading) {
		if (job.getDriverId() != null) {
			send(job.getDriverId(), Protocol.line(Protocol.ALERT, job.getId(), reading.getCelsius(),
					job.getTempMin(), job.getTempMax()));
		}
	}

	/** Accepts connections until stopped, each on its own handler thread. */
	private void acceptConnections() {
		while (running) {
			try {
				Socket socket = serverSocket.accept();
				clients.execute(new ClientHandler(socket, this));
			} catch (IOException e) {
				if (running) {
					System.err.println("Connection not accepted: " + e.getMessage());
				}
			}
		}
	}

	/**
	 * Passes on a UDP reading, but only from a driver who is logged in and only
	 * for that driver's own job. The job check happens when it is stored.
	 *
	 * @param reading the reading
	 */
	private void acceptReading(TempReading reading) {
		if (isOnline(reading.getDriverId())) {
			telemetry.submit(reading);
		}
	}

	/**
	 * Checks a login.
	 *
	 * @param idText the driver ID as typed
	 * @param pin    the PIN as typed
	 * @return the driver, or null if the ID or PIN is wrong or the driver is not
	 *         active
	 * @throws SQLException if the database fails
	 */
	Driver login(String idText, String pin) throws SQLException {
		int id;
		try {
			id = Integer.parseInt(idText.trim());
		} catch (NumberFormatException e) {
			return null;
		}
		Driver d = driverDao.findById(id);
		return d != null && d.isActive() && d.getPin().equals(pin) ? d : null;
	}

	/**
	 * Records a logged-in driver. If the same driver was already connected, the
	 * older connection is closed.
	 *
	 * @param handler the new connection
	 */
	void register(ClientHandler handler) {
		Driver d = handler.getDriver();
		ClientHandler old = online.put(d.getId(), handler);
		if (old != null && old != handler) {
			old.close();
		}
		for (DispatchListener l : listeners) {
			l.driverOnline(d);
		}
	}

	/**
	 * Forgets a connection that ended, unless a newer one for the same driver has
	 * replaced it.
	 *
	 * @param handler the connection
	 */
	void unregister(ClientHandler handler) {
		Driver d = handler.getDriver();
		if (online.remove(d.getId(), handler)) {
			for (DispatchListener l : listeners) {
				l.driverOffline(d);
			}
		}
	}

	/**
	 * Moves a driver's job to a new status.
	 *
	 * @param driver the driver
	 * @param jobId  the job
	 * @param next   PICKED_UP, DELIVERED or EXCEPTION
	 * @param note   detail for the custody trail
	 * @return the updated job and its event
	 * @throws DeliverAidException if the job is not this driver's or the move is
	 *                             not allowed
	 * @throws SQLException        if the database fails
	 */
	Transition recordEvent(Driver driver, int jobId, JobStatus next, String note)
			throws DeliverAidException, SQLException {
		if (!DRIVER_MOVES.contains(next)) {
			throw new DeliverAidException("err.illegalMove", JobDAOImpl.ILLEGAL_MOVE);
		}
		Job job = jobDao.findById(jobId);
		if (job == null || job.getDriverId() == null || job.getDriverId() != driver.getId()) {
			throw new DeliverAidException("err.notYourJob", NOT_YOURS);
		}
		Transition t = jobDao.advance(jobId, next, null, driver.getName(), note);
		for (DispatchListener l : listeners) {
			l.jobChanged(t);
		}
		return t;
	}

	/**
	 * Lists a driver's jobs still to do, as ASSIGN messages.
	 *
	 * @param driver the driver
	 * @return one ASSIGN message per open job assigned to the driver
	 * @throws SQLException if the database fails
	 */
	List<String> jobLinesFor(Driver driver) throws SQLException {
		Map<Integer, Location> places = locations();
		List<String> lines = new ArrayList<>();
		for (Job job : jobDao.findAll()) {
			if (job.getDriverId() != null && job.getDriverId() == driver.getId() && job.getStatus().isOpen()) {
				lines.add(jobLine(job, places));
			}
		}
		return lines;
	}

	/**
	 * Builds the ASSIGN message for one job.
	 *
	 * @param job the job
	 * @return the message
	 * @throws SQLException if the job's places cannot be read
	 */
	String jobLine(Job job) throws SQLException {
		return jobLine(job, locations());
	}

	private String jobLine(Job job, Map<Integer, Location> places) {
		Location from = places.get(job.getPickupLocationId());
		Location to = places.get(job.getDropoffLocationId());
		return Protocol.line(Protocol.ASSIGN, job.getId(), job.getStatus(), job.getPickupBy(), job.getDropoffBy(),
				job.getTempMin(), job.getTempMax(), from == null ? "" : from.getLabel(),
				from == null ? "" : from.getAddress(), to == null ? "" : to.getLabel(),
				to == null ? "" : to.getAddress());
	}

	private Map<Integer, Location> locations() throws SQLException {
		Map<Integer, Location> map = new HashMap<>();
		for (Location l : locationDao.findAll()) {
			map.put(l.getId(), l);
		}
		return map;
	}

	/**
	 * Sends a message to a driver if logged in.
	 *
	 * @param driverId the driver
	 * @param message  the message
	 */
	private void send(int driverId, String message) {
		ClientHandler h = online.get(driverId);
		if (h != null) {
			h.send(message);
		}
	}

	/**
	 * Looks up a message for driver apps.
	 *
	 * @param key the message key
	 * @return the English text, or the key itself if it is unknown
	 */
	String text(String key) {
		try {
			return text.getString(key);
		} catch (MissingResourceException e) {
			return key;
		}
	}
}
