/*
 * File: TelemetrySource.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.server;

/**
 * A thread that receives temperature readings over UDP and hands each one on.
 * Two versions exist: {@link TelemetryReceiver} blocks on a DatagramSocket;
 * {@link NioTelemetryReceiver} uses a non-blocking DatagramChannel and a
 * Selector. The dispatch server picks one at start-up.
 *
 * @author James Lee
 */
public interface TelemetrySource {

	/** Starts receiving on the source's own thread. */
	void start();

	/**
	 * Returns the UDP port actually opened.
	 *
	 * @return the UDP port actually opened
	 */
	int getPort();

	/** Stops receiving and closes the port. */
	void shutdown();

	/**
	 * Waits for the receiving thread to finish.
	 *
	 * @param millis longest wait, in milliseconds
	 * @throws InterruptedException if interrupted while waiting
	 */
	void join(long millis) throws InterruptedException;
}
