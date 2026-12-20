/*
 * File: TelemetryProcessor.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.server;

import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import deliveraid.dao.JobDAO;
import deliveraid.dao.JobDAOImpl;
import deliveraid.dao.TempReadingDAO;
import deliveraid.dao.TempReadingDAOImpl;
import deliveraid.model.Job;
import deliveraid.model.TempReading;

/**
 * Producer/consumer pipeline for temperature readings, built on
 * {@code java.util.concurrent}. Any thread may {@link #submit} a reading (the
 * producers: network receivers or simulated sensors); one worker thread (the
 * consumer) stores each reading and checks it against its job's allowed range.
 * <p>
 * {@link LinkedBlockingQueue} does the locking and waiting that the demo's
 * TelemetryBuffer does by hand with synchronized, wait and notifyAll.
 *
 * @author James Lee
 */
public class TelemetryProcessor {

	/** Most readings that may wait at once; beyond this, new readings are dropped. */
	private static final int CAPACITY = 1000;

	/** Readings waiting to be stored. Thread-safe. */
	private final BlockingQueue<TempReading> queue = new LinkedBlockingQueue<>(CAPACITY);

	/** Told about each stored reading and excursion. Safe to change while in use. */
	private final List<TelemetryListener> listeners = new CopyOnWriteArrayList<>();

	/** Stores readings. */
	private final TempReadingDAO readingDao = new TempReadingDAOImpl();

	/** Looks up each reading's job to check its range. */
	private final JobDAO jobDao = new JobDAOImpl();

	/** Runs the single consumer. */
	private ExecutorService worker;

	/** True between start and stop; read by the consumer on every loop. */
	private volatile boolean running;

	/**
	 * Creates a stopped processor; {@link #start()} begins storing readings.
	 */
	public TelemetryProcessor() {
	}

	/**
	 * Adds a listener.
	 *
	 * @param listener to be told about readings and excursions
	 */
	public void addListener(TelemetryListener listener) {
		listeners.add(listener);
	}

	/** Starts the consumer thread, named "telemetry-writer". */
	public synchronized void start() {
		if (running) {
			return;
		}
		running = true;
		worker = Executors.newSingleThreadExecutor(r -> {
			Thread t = new Thread(r, "telemetry-writer");
			t.setDaemon(true);
			t.setPriority(Thread.NORM_PRIORITY);
			return t;
		});
		worker.execute(this::consume);
	}

	/**
	 * Queues a reading for storage. Never blocks: if the queue is full the
	 * reading is dropped, which is acceptable for telemetry because the next
	 * reading follows within seconds.
	 *
	 * @param reading the reading
	 * @return true if queued, false if dropped
	 */
	public boolean submit(TempReading reading) {
		return running && queue.offer(reading);
	}

	/**
	 * Stops the consumer after it stores the readings already queued, waiting up
	 * to the given time.
	 *
	 * @param timeoutMs how long to wait for the queue to drain
	 * @throws InterruptedException if interrupted while waiting
	 */
	public synchronized void stop(long timeoutMs) throws InterruptedException {
		if (!running) {
			return;
		}
		running = false;
		worker.shutdown();
		if (!worker.awaitTermination(timeoutMs, TimeUnit.MILLISECONDS)) {
			worker.shutdownNow();
		}
	}

	/**
	 * Returns how many readings are waiting.
	 *
	 * @return how many readings are waiting
	 */
	public int pending() {
		return queue.size();
	}

	/**
	 * The consumer loop: waits up to half a second for each reading, so it
	 * notices a stop request promptly, then stores and checks it. It keeps going
	 * after a stop request until the queue is empty.
	 */
	private void consume() {
		while (running || !queue.isEmpty()) {
			try {
				TempReading reading = queue.poll(500, TimeUnit.MILLISECONDS);
				if (reading != null) {
					process(reading);
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			} catch (SQLException e) {
				System.err.println("Telemetry reading not stored: " + e.getMessage());
			}
		}
	}

	/**
	 * Stores one reading and reports it, and reports an excursion if it is
	 * outside its job's range.
	 *
	 * @param reading the reading
	 * @throws SQLException if the database fails
	 */
	private void process(TempReading reading) throws SQLException {
		readingDao.insert(reading);
		for (TelemetryListener l : listeners) {
			l.onReading(reading);
		}
		Job job = jobDao.findById(reading.getJobId());
		if (job != null && (reading.getCelsius() < job.getTempMin() || reading.getCelsius() > job.getTempMax())) {
			for (TelemetryListener l : listeners) {
				l.onExcursion(job, reading);
			}
		}
	}
}
