/*
 * File: SensorSimulator.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.demo;

import java.util.Random;

/**
 * A producer: simulates one driver's cooler sensor, putting a reading into the
 * buffer at a fixed interval until stopped.
 * <p>
 * It implements {@link Runnable} rather than extending {@link Thread}: the class
 * describes a job to do, and the caller decides which thread runs it. That
 * leaves the class free to extend something else, and the same job can be
 * handed to a thread pool.
 *
 * @author James Lee
 */
public class SensorSimulator implements Runnable {

	/** Where readings go. */
	private final TelemetryBuffer buffer;

	/** The driver whose cooler this sensor is in. */
	private final int driverId;

	/** Time between readings, in milliseconds. */
	private final long intervalMs;

	/** Makes readings vary. */
	private final Random random = new Random();

	/**
	 * Set to false by another thread to stop this one. {@code volatile} makes
	 * that change visible to this thread at once.
	 */
	private volatile boolean running = true;

	/**
	 * Sensor simulator.
	 *
	 * @param buffer     where readings go
	 * @param driverId   the sensor's driver
	 * @param intervalMs time between readings
	 */
	public SensorSimulator(TelemetryBuffer buffer, int driverId, long intervalMs) {
		this.buffer = buffer;
		this.driverId = driverId;
		this.intervalMs = intervalMs;
	}

	/**
	 * Produces readings until stopped: mostly 2 to 8 degrees, with an occasional
	 * excursion.
	 */
	@Override
	public void run() {
		try {
			while (running) {
				double celsius = random.nextInt(10) == 0 ? 9 + random.nextDouble() * 3
						: 3 + random.nextDouble() * 4;
				buffer.put(driverId, celsius);
				Thread.sleep(intervalMs);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		System.out.println(Thread.currentThread().getName() + " stopped");
	}

	/** Asks the sensor to stop after its current reading. */
	public void stop() {
		running = false;
	}
}
