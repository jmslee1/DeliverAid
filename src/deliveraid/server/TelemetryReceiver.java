/*
 * File: TelemetryReceiver.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.server;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.function.Consumer;

import deliveraid.model.TempReading;

/**
 * Receives temperature readings sent by driver apps over UDP, one reading per
 * datagram, and hands each one on.
 * <p>
 * UDP suits telemetry: each reading is small and stands alone, a lost reading
 * is replaced seconds later, and there is no connection to keep open. Logins
 * and events, which must not be lost, go over TCP instead.
 *
 * @author James Lee
 */
public final class TelemetryReceiver extends Thread {

	/** Largest datagram accepted, in bytes; a reading is far smaller. */
	private static final int MAX_BYTES = 256;

	/** Receives the datagrams. */
	private final DatagramSocket socket;

	/** Gets each reading that arrives. */
	private final Consumer<TempReading> target;

	/** Set to false to stop the thread. */
	private volatile boolean running = true;

	/**
	 * Opens the UDP port. Call {@link #start()} to begin receiving.
	 *
	 * @param port   the port, or 0 for any free port
	 * @param target gets each reading, on this thread
	 * @throws SocketException if the port cannot be opened
	 */
	public TelemetryReceiver(int port, Consumer<TempReading> target) throws SocketException {
		super("telemetry-udp");
		setDaemon(true);
		this.target = target;
		socket = new DatagramSocket(port);
		socket.setSoTimeout(500);
	}

	/** @return the port actually opened */
	public int getPort() {
		return socket.getLocalPort();
	}

	/**
	 * Receives datagrams until shut down. It waits at most half a second for each,
	 * so it notices a shutdown promptly; unreadable datagrams are ignored.
	 */
	@Override
	public void run() {
		byte[] buffer = new byte[MAX_BYTES];
		while (running) {
			DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
			try {
				socket.receive(packet);
				TempReading reading = parse(
						new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8));
				if (reading != null) {
					target.accept(reading);
				}
			} catch (SocketTimeoutException e) {
				// Nothing arrived; check running and wait again.
			} catch (IOException e) {
				if (running) {
					System.err.println("Telemetry receive failed: " + e.getMessage());
				}
			}
		}
		socket.close();
	}

	/** Stops receiving and closes the port. */
	public void shutdown() {
		running = false;
		socket.close();
	}

	/**
	 * Reads one TEMP message. The reading is stamped with the server's clock, so
	 * every reading uses the same time source.
	 *
	 * @param message the datagram's text
	 * @return the reading, or null if the message is not a valid TEMP message
	 */
	static TempReading parse(String message) {
		String[] f = Protocol.fields(message.trim());
		if (f.length != 4 || !Protocol.TEMP.equals(f[0])) {
			return null;
		}
		try {
			TempReading r = new TempReading();
			r.setDriverId(Integer.parseInt(f[1]));
			r.setJobId(Integer.parseInt(f[2]));
			r.setCelsius(Double.parseDouble(f[3]));
			r.setTime(LocalDateTime.now().withNano(0));
			return r;
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
