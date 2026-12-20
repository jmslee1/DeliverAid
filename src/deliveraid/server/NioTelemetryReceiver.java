/*
 * File: NioTelemetryReceiver.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.server;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.function.Consumer;

import deliveraid.model.TempReading;

/**
 * Receives temperature readings over UDP with non-blocking I/O: a
 * {@link DatagramChannel} in non-blocking mode, registered with a
 * {@link Selector} that reports when datagrams are waiting.
 * <p>
 * Where {@link TelemetryReceiver} blocks in {@code receive()} on one socket, a
 * selector lets one thread watch many channels at once and read only those that
 * are ready; this receiver watches one, but more ports could be added to the
 * same selector without another thread. Readings are read and parsed exactly as
 * in TelemetryReceiver.
 *
 * @author James Lee
 */
public final class NioTelemetryReceiver extends Thread implements TelemetrySource {

	/** Largest datagram accepted, in bytes. */
	private static final int MAX_BYTES = 256;

	/** The UDP channel, non-blocking. */
	private final DatagramChannel channel;

	/** Tells this thread when the channel has datagrams to read. */
	private final Selector selector;

	/** Gets each reading that arrives. */
	private final Consumer<TempReading> target;

	/** The port actually opened. */
	private final int port;

	/** Set to false to stop the thread. */
	private volatile boolean running = true;

	/**
	 * Opens the UDP port. Call {@link #start()} to begin receiving.
	 *
	 * @param port   the port, or 0 for any free port
	 * @param target gets each reading, on this thread
	 * @throws IOException if the port cannot be opened
	 */
	public NioTelemetryReceiver(int port, Consumer<TempReading> target) throws IOException {
		super("telemetry-nio");
		setDaemon(true);
		this.target = target;
		channel = DatagramChannel.open();
		try {
			channel.bind(new InetSocketAddress(port));
			channel.configureBlocking(false);
			selector = Selector.open();
			channel.register(selector, SelectionKey.OP_READ);
			this.port = ((InetSocketAddress) channel.getLocalAddress()).getPort();
		} catch (IOException e) {
			channel.close();
			throw e;
		}
	}

	@Override
	public int getPort() {
		return port;
	}

	/**
	 * Waits up to half a second at a time for the selector to report waiting
	 * datagrams, then reads every one of them without blocking.
	 */
	@Override
	public void run() {
		ByteBuffer buffer = ByteBuffer.allocate(MAX_BYTES);
		while (running) {
			try {
				if (selector.select(500) == 0) {
					continue;
				}
				Iterator<SelectionKey> keys = selector.selectedKeys().iterator();
				while (keys.hasNext()) {
					SelectionKey key = keys.next();
					keys.remove();
					if (key.isReadable()) {
						readAll(buffer);
					}
				}
			} catch (IOException e) {
				if (running) {
					System.err.println("Telemetry receive failed: " + e.getMessage());
				}
			}
		}
		close();
	}

	/**
	 * Reads datagrams until none are left; {@code receive} returns null at once
	 * when the channel is empty, because it is non-blocking.
	 *
	 * @param buffer reused for each datagram
	 * @throws IOException if reading fails
	 */
	private void readAll(ByteBuffer buffer) throws IOException {
		buffer.clear();
		while (channel.receive(buffer) != null) {
			buffer.flip();
			TempReading reading = TelemetryReceiver.parse(StandardCharsets.UTF_8.decode(buffer).toString());
			if (reading != null) {
				target.accept(reading);
			}
			buffer.clear();
		}
	}

	@Override
	public void shutdown() {
		running = false;
		selector.wakeup();
	}

	private void close() {
		try {
			selector.close();
			channel.close();
		} catch (IOException e) {
			// Already closed.
		}
	}
}
