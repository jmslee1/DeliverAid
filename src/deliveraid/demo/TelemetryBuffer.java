/*
 * File: TelemetryBuffer.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.demo;

/**
 * A fixed-size buffer shared by sensor threads (producers) and a writer thread
 * (consumer), built on the object's own monitor: {@code synchronized} methods
 * with {@code wait()} and {@code notifyAll()}.
 * <p>
 * A producer that finds the buffer full waits until the consumer makes room; a
 * consumer that finds it empty waits until a producer adds a reading. Readings
 * leave in the order they arrived (a circular queue).
 *
 * @author James Lee
 */
public class TelemetryBuffer {

	/** Storage for the readings, reused in a circle. */
	private final double[] readings;

	/** Driver of each stored reading, parallel to {@link #readings}. */
	private final int[] drivers;

	/** Index of the oldest reading, the next one {@link #take()} returns. */
	private int head;

	/** Number of readings currently stored. */
	private int count;

	/**
	 * Creates an empty buffer.
	 *
	 * @param capacity how many readings it can hold at once
	 */
	public TelemetryBuffer(int capacity) {
		readings = new double[capacity];
		drivers = new int[capacity];
	}

	/**
	 * Adds a reading, waiting while the buffer is full.
	 *
	 * @param driverId the sensor's driver
	 * @param celsius  the temperature
	 * @throws InterruptedException if the thread is interrupted while waiting
	 */
	public synchronized void put(int driverId, double celsius) throws InterruptedException {
		while (count == readings.length) {
			wait();
		}
		int tail = (head + count) % readings.length;
		readings[tail] = celsius;
		drivers[tail] = driverId;
		count++;
		notifyAll();
	}

	/**
	 * Removes the oldest reading, waiting while the buffer is empty.
	 *
	 * @return {driverId, celsius}
	 * @throws InterruptedException if the thread is interrupted while waiting
	 */
	public synchronized double[] take() throws InterruptedException {
		while (count == 0) {
			wait();
		}
		double[] result = { drivers[head], readings[head] };
		head = (head + 1) % readings.length;
		count--;
		notifyAll();
		return result;
	}

	/**
	 * Returns how many readings are waiting.
	 *
	 * @return how many readings are waiting
	 */
	public synchronized int size() {
		return count;
	}
}
