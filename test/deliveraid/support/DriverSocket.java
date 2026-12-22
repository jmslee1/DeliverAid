package deliveraid.support;

import static org.junit.jupiter.api.Assertions.fail;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import deliveraid.server.Protocol;

/** A raw TCP client that speaks the driver protocol, for tests against a running server. */
public final class DriverSocket implements AutoCloseable {

	private static final int TIMEOUT_MS = 5000;

	private final Socket socket;
	private final PrintWriter out;
	private final BufferedReader in;
	private final List<String> received = new ArrayList<>();

	public DriverSocket(int port) throws IOException {
		socket = new Socket(InetAddress.getLoopbackAddress(), port);
		socket.setSoTimeout(TIMEOUT_MS);
		out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
		in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
	}

	public void send(String command, Object... fields) {
		out.println(Protocol.line(command, fields));
	}

	/** Reads lines until one starts with the given fields joined by tabs; fails after the timeout. */
	public String expect(Object... prefixFields) throws IOException {
		String prefix = Protocol.line(String.valueOf(prefixFields[0]),
				java.util.Arrays.copyOfRange(prefixFields, 1, prefixFields.length));
		try {
			String line;
			while ((line = in.readLine()) != null) {
				received.add(line);
				if (line.startsWith(prefix)) {
					return line;
				}
			}
			fail("Connection closed before '" + show(prefix) + "'. Received: " + shown());
		} catch (SocketTimeoutException e) {
			fail("No '" + show(prefix) + "' within " + TIMEOUT_MS + " ms. Received: " + shown());
		}
		return null;
	}

	/** Logs in and waits for WELCOME. */
	public DriverSocket login(int driverId, String pin, String name) throws IOException {
		send(Protocol.HELLO, driverId, pin);
		expect(Protocol.WELCOME, name);
		return this;
	}

	public static void sendTelemetry(int port, int driverId, int jobId, double celsius) throws IOException {
		byte[] data = Protocol.line(Protocol.TELEMETRY, driverId, jobId, celsius).getBytes(StandardCharsets.UTF_8);
		try (DatagramSocket udp = new DatagramSocket()) {
			udp.send(new DatagramPacket(data, data.length, InetAddress.getLoopbackAddress(), port));
		}
	}

	private String shown() {
		return received.stream().map(DriverSocket::show).toList().toString();
	}

	private static String show(String line) {
		return line.replace(Protocol.SEP, " | ");
	}

	@Override
	public void close() throws IOException {
		socket.close();
	}
}
