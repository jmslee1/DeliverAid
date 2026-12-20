/*
 * File: NetworkDemo.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.demo;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import deliveraid.dao.ClientDAOImpl;
import deliveraid.dao.DBConnection;
import deliveraid.dao.DriverDAOImpl;
import deliveraid.dao.JobDAOImpl;
import deliveraid.dao.LocationDAOImpl;
import deliveraid.dao.Transition;
import deliveraid.model.Client;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;
import deliveraid.model.Location;
import deliveraid.server.DispatchListener;
import deliveraid.server.DispatchServer;
import deliveraid.server.Protocol;

/**
 * Runs the dispatch server against an in-memory database and plays one driver
 * shift against it over real TCP and UDP sockets on this computer, printing
 * every message in both directions.
 *
 * @author James Lee
 */
public final class NetworkDemo {

	/** Pause between steps so the printed messages stay in order. */
	private static final int PAUSE_MS = 600;

	private NetworkDemo() {
	}

	/**
	 * Runs the program.
	 *
	 * @param args not used
	 * @throws Exception if the database or a socket fails
	 */
	public static void main(String[] args) throws Exception {
		DBConnection.useDatabase(DBConnection.MEMORY_URL);
		JobDAOImpl jobs = new JobDAOImpl();
		Driver ana = driver("Ana", "1234");
		Driver ben = driver("Ben", "5678");
		int[] ids = createJobs(3);
		jobs.advance(ids[0], JobStatus.ASSIGNED, ana.getId(), "dispatcher", ana.getName());
		jobs.advance(ids[1], JobStatus.ASSIGNED, ana.getId(), "dispatcher", ana.getName());

		DispatchServer server = new DispatchServer();
		server.addListener(new DispatchListener() {
			@Override
			public void driverOnline(Driver d) {
				System.out.println("  console: " + d.getName() + " is online");
			}

			@Override
			public void driverOffline(Driver d) {
				System.out.println("  console: " + d.getName() + " is offline");
			}

			@Override
			public void jobChanged(Transition t) {
				System.out.println("  console: " + t.job() + " is now " + t.job().getStatus());
			}
		});
		server.start();
		System.out.println("Server listening: TCP " + server.getPort() + ", UDP " + server.getTelemetryPort());

		step("1. Wrong PIN");
		try (Socket s = new Socket("localhost", Protocol.PORT)) {
			PrintWriter out = writer(s);
			BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
			say(out, Protocol.line(Protocol.HELLO, ana.getId(), "0000"));
			System.out.println("  driver <- " + in.readLine());
		}

		step("2. Log in: the server sends Ana's open jobs");
		Socket socket = new Socket("localhost", Protocol.PORT);
		PrintWriter out = writer(socket);
		listen(socket);
		say(out, Protocol.line(Protocol.HELLO, ana.getId(), "1234"));
		pause();

		step("3. Pick up " + "J-" + ids[0]);
		say(out, Protocol.line(Protocol.EVENT, ids[0], JobStatus.PICKED_UP, "Cooler sealed"));
		pause();

		step("4. Try to pick up J-" + ids[2] + ", which is not Ana's");
		say(out, Protocol.line(Protocol.EVENT, ids[2], JobStatus.PICKED_UP, ""));
		pause();

		step("5. Send two readings over UDP; the second is too warm");
		try (DatagramSocket udp = new DatagramSocket()) {
			temp(udp, ana.getId(), ids[0], 5.0);
			temp(udp, ana.getId(), ids[0], 9.6);
		}
		Thread.sleep(1500);

		step("6. Dispatcher assigns J-" + ids[2] + " to Ana: pushed at once");
		Transition t = jobs.advance(ids[2], JobStatus.ASSIGNED, ana.getId(), "dispatcher", ana.getName());
		server.pushJob(t.job(), null);
		pause();

		step("7. Dispatcher moves J-" + ids[1] + " to Ben: removed from Ana's list");
		t = jobs.advance(ids[1], JobStatus.ASSIGNED, ben.getId(), "dispatcher", ben.getName());
		server.pushJob(t.job(), ana.getId());
		pause();

		step("8. Deliver J-" + ids[0]);
		say(out, Protocol.line(Protocol.EVENT, ids[0], JobStatus.DELIVERED, ""));
		pause();

		step("9. Log out");
		say(out, Protocol.BYE);
		pause();
		socket.close();

		server.stop();
		System.out.println();
		System.out.println("Server stopped.");
	}

	/** Prints a step heading. */
	private static void step(String title) {
		System.out.println();
		System.out.println(title);
	}

	/** Sends one TCP message and prints it. */
	private static void say(PrintWriter out, String message) {
		System.out.println("  driver -> " + message.replace(Protocol.SEP, " | "));
		out.println(message);
	}

	/** Sends one UDP reading and prints it. */
	private static void temp(DatagramSocket udp, int driverId, int jobId, double celsius) throws Exception {
		String message = Protocol.line(Protocol.TELEMETRY, driverId, jobId, celsius);
		byte[] data = message.getBytes(StandardCharsets.UTF_8);
		udp.send(new DatagramPacket(data, data.length, InetAddress.getLoopbackAddress(), Protocol.TELEMETRY_PORT));
		System.out.println("  driver => " + message.replace(Protocol.SEP, " | ") + "   (UDP)");
	}

	/** Prints every message the server sends, on a separate thread. */
	private static void listen(Socket socket) throws Exception {
		BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
		Thread reader = new Thread(() -> {
			try {
				String line;
				while ((line = in.readLine()) != null) {
					System.out.println("  driver <- " + line.replace(Protocol.SEP, " | "));
				}
			} catch (Exception e) {
				// Socket closed.
			}
		}, "driver-reader");
		reader.setDaemon(true);
		reader.start();
	}

	private static PrintWriter writer(Socket s) throws Exception {
		return new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
	}

	private static void pause() throws InterruptedException {
		Thread.sleep(PAUSE_MS);
	}

	private static Driver driver(String name, String pin) throws Exception {
		Driver d = new Driver();
		d.setName(name);
		d.setPin(pin);
		d.setActive(true);
		return new DriverDAOImpl().insert(d);
	}

	/**
	 * Creates a client, two locations and some unassigned jobs.
	 *
	 * @param n how many jobs
	 * @return the job IDs
	 * @throws Exception if the database fails
	 */
	private static int[] createJobs(int n) throws Exception {
		Client c = new Client();
		c.setName("Clinic A");
		c.setType("Clinic");
		new ClientDAOImpl().insert(c);
		Location a = location(c, "Front desk", "123 Main St");
		Location b = location(c, "Main lab", "456 Bank St");

		int[] ids = new int[n];
		for (int i = 0; i < n; i++) {
			Job j = new Job();
			j.setClientId(c.getId());
			j.setPickupLocationId(a.getId());
			j.setDropoffLocationId(b.getId());
			j.setPickupBy(LocalDateTime.now().plusHours(1).withNano(0).withSecond(0));
			j.setDropoffBy(LocalDateTime.now().plusHours(2).withNano(0).withSecond(0));
			j.setTempMin(2);
			j.setTempMax(8);
			ids[i] = new JobDAOImpl().insert(j, "dispatcher").job().getId();
		}
		return ids;
	}

	private static Location location(Client c, String label, String address) throws Exception {
		Location l = new Location();
		l.setClientId(c.getId());
		l.setLabel(label);
		l.setAddress(address);
		l.setLat(45.40);
		l.setLon(-75.69);
		return new LocationDAOImpl().insert(l);
	}
}
