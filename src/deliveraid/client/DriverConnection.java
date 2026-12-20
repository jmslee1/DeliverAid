/*
 * File: DriverConnection.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import deliveraid.model.JobStatus;
import deliveraid.server.Protocol;

/**
 * The driver app's link to the dispatch server: a TCP connection for login,
 * jobs and events, and a UDP socket for temperature readings.
 * <p>
 * Three threads are involved. The caller's thread opens the connection. A
 * reader thread waits for server messages and passes each one to the
 * {@link Listener}. A sender thread does every write, so the user interface
 * never waits on the network.
 *
 * @author James Lee
 */
public final class DriverConnection {

	/**
	 * Told about messages from the server. Called on the reader thread: a Swing
	 * window must hand the work to the event thread with EventQueue.invokeLater.
	 */
	public interface Listener {

		/**
		 * The server accepted the login.
		 *
		 * @param driverName login accepted for this driver
		 */
		void welcome(String driverName);

		/**
		 * The server refused the login.
		 *
		 * @param reason login refused; the connection is closed
		 */
		void denied(String reason);

		/**
		 * The server sent a job to add or update.
		 *
		 * @param job a job to add or update
		 */
		void job(DriverJob job);

		/**
		 * The server took a job off the driver's list.
		 *
		 * @param jobId a job to take off the list
		 */
		void removed(int jobId);

		/**
		 * The server recorded an event.
		 *
		 * @param jobId  the job
		 * @param status the status the server recorded
		 */
		void acknowledged(int jobId, JobStatus status);

		/**
		 * The server refused an event.
		 *
		 * @param reason why the server refused an event
		 */
		void refused(String reason);

		/**
		 * The server reported a reading outside the job's range.
		 *
		 * @param jobId   the job
		 * @param celsius the reading that was out of range
		 * @param min     lowest allowed
		 * @param max     highest allowed
		 */
		void alert(int jobId, double celsius, double min, double max);

		/** The connection was lost without the driver logging out. */
		void disconnected();
	}

	/** Longest wait for the server to answer a connection attempt, in milliseconds. */
	private static final int CONNECT_TIMEOUT_MS = 5000;

	/** Does every write, in order, off the user interface thread. */
	private final ExecutorService sender = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "driver-sender");
		t.setDaemon(true);
		return t;
	});

	private Listener listener;
	private Socket socket;
	private PrintWriter out;
	private DatagramSocket udp;
	private InetAddress serverAddress;
	private int driverId;

	/** True once the driver logs out or is refused, so a closed socket is expected. */
	private volatile boolean closing;

	/**
	 * Creates an unconnected link: set a listener, then call {@link #open}.
	 */
	public DriverConnection() {
	}

	/**
	 * Sets the listener.
	 *
	 * @param listener to be told about server messages; set before {@link #open}
	 */
	public void setListener(Listener listener) {
		this.listener = listener;
	}

	/**
	 * Connects to the server and sends the login. Blocks for up to five seconds,
	 * so call it off the event thread. The answer arrives later as
	 * {@link Listener#welcome} or {@link Listener#denied}.
	 *
	 * @param host     server host name or IP address
	 * @param port     server TCP port
	 * @param driverId the driver
	 * @param pin      the driver's PIN
	 * @throws UnknownHostException   if no computer has that host name
	 * @throws SocketTimeoutException if the server does not answer in time
	 * @throws ConnectException       if nothing is listening on that port
	 * @throws IOException            if the connection fails for another reason
	 */
	public void open(String host, int port, int driverId, String pin) throws IOException {
		this.driverId = driverId;
		socket = new Socket();
		socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
		serverAddress = socket.getInetAddress();
		out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
		udp = new DatagramSocket();

		BufferedReader in = new BufferedReader(
				new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
		Thread reader = new Thread(() -> read(in), "driver-reader");
		reader.setDaemon(true);
		reader.start();

		out.println(Protocol.line(Protocol.HELLO, driverId, pin));
	}

	/**
	 * Reports a pickup, delivery or problem.
	 *
	 * @param jobId  the job
	 * @param status PICKED_UP, DELIVERED or EXCEPTION
	 * @param note   detail for the custody trail, may be empty
	 */
	public void sendEvent(int jobId, JobStatus status, String note) {
		sender.execute(() -> out.println(Protocol.line(Protocol.EVENT, jobId, status, note)));
	}

	/**
	 * Sends one temperature reading over UDP. A lost reading is not resent: the
	 * next one follows shortly.
	 *
	 * @param jobId   the job in the cooler
	 * @param celsius the temperature
	 */
	public void sendReading(int jobId, double celsius) {
		double rounded = Math.round(celsius * 10) / 10.0;
		sender.execute(() -> {
			byte[] data = Protocol.line(Protocol.TELEMETRY, driverId, jobId, rounded).getBytes(StandardCharsets.UTF_8);
			try {
				udp.send(new DatagramPacket(data, data.length, serverAddress, Protocol.TELEMETRY_PORT));
			} catch (IOException e) {
				System.err.println("Reading not sent: " + e.getMessage());
			}
		});
	}

	/**
	 * Logs out: sends BYE and closes both sockets, waiting up to a second for
	 * writes already queued.
	 */
	public void close() {
		closing = true;
		sender.execute(() -> {
			if (out != null) {
				out.println(Protocol.BYE);
			}
			closeSockets();
		});
		sender.shutdown();
		try {
			sender.awaitTermination(1, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/**
	 * The reader thread: passes each message on until the connection closes.
	 *
	 * @param in the connection's input
	 */
	private void read(BufferedReader in) {
		try {
			String message;
			while ((message = in.readLine()) != null) {
				dispatch(Protocol.fields(message));
			}
		} catch (IOException e) {
			// The connection dropped; handled below.
		} finally {
			closeSockets();
			if (!closing) {
				listener.disconnected();
			}
		}
	}

	/**
	 * Turns one server message into a listener call. Unreadable messages are
	 * skipped.
	 *
	 * @param f the message split into fields
	 */
	private void dispatch(String[] f) {
		try {
			switch (f[0]) {
			case Protocol.WELCOME -> listener.welcome(f[1]);
			case Protocol.DENIED -> {
				closing = true;
				listener.denied(f[1]);
			}
			case Protocol.ASSIGN -> listener.job(DriverJob.parse(f));
			case Protocol.REMOVE -> listener.removed(Integer.parseInt(f[1]));
			case Protocol.ACK -> listener.acknowledged(Integer.parseInt(f[1]), JobStatus.valueOf(f[2]));
			case Protocol.ERR -> listener.refused(f[1]);
			case Protocol.ALERT -> listener.alert(Integer.parseInt(f[1]), Double.parseDouble(f[2]),
					Double.parseDouble(f[3]), Double.parseDouble(f[4]));
			default -> System.err.println("Unknown message: " + f[0]);
			}
		} catch (RuntimeException e) {
			System.err.println("Unreadable message: " + String.join(" ", f));
		}
	}

	/** Closes both sockets; safe to call more than once. */
	private void closeSockets() {
		try {
			if (socket != null) {
				socket.close();
			}
		} catch (IOException e) {
			// Already closed.
		}
		if (udp != null) {
			udp.close();
		}
	}
}
