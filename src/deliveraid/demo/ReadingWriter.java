/*
 * File: ReadingWriter.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.demo;

/**
 * The consumer: takes readings from the buffer and records them, flagging any
 * outside 2 to 8 degrees.
 * <p>
 * It extends {@link Thread} directly, the other way of creating a thread: the
 * class is itself the thread, which suits a single long-lived worker that owns
 * its own stop logic.
 *
 * @author James Lee
 */
public class ReadingWriter extends Thread {

	/** Lowest allowed temperature. */
	private static final double MIN = 2;

	/** Highest allowed temperature. */
	private static final double MAX = 8;

	/** Where readings come from. */
	private final TelemetryBuffer buffer;

	/** Set to false to stop after the buffer is empty. */
	private volatile boolean running = true;

	/** Readings recorded so far. */
	private int recorded;

	/**
	 * Reading writer.
	 *
	 * @param buffer where readings come from
	 */
	public ReadingWriter(TelemetryBuffer buffer) {
		super("writer");
		this.buffer = buffer;
	}

	/** Records readings until stopped and the buffer is empty. */
	@Override
	public void run() {
		try {
			while (running || buffer.size() > 0) {
				double[] r = buffer.take();
				recorded++;
				String flag = r[1] < MIN || r[1] > MAX ? "  ** EXCURSION **" : "";
				System.out.printf("writer: driver %d  %.1f C%s%n", (int) r[0], r[1], flag);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		System.out.println("writer stopped after " + recorded + " readings");
	}

	/**
	 * Asks the writer to stop, and interrupts it in case it is waiting on an
	 * empty buffer.
	 */
	public void shutdown() {
		running = false;
		interrupt();
	}
}
