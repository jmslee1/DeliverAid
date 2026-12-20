/*
 * File: ServerMain.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.server;

import java.util.Scanner;

import deliveraid.dao.Transition;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.TempReading;

/**
 * Runs the dispatch server on its own, without the console, using the
 * application database. It prints what drivers do and stops when Enter is
 * pressed.
 *
 * @author James Lee
 */
public final class ServerMain {

	private ServerMain() {
	}

	/**
	 * Runs the program.
	 *
	 * @param args not used
	 * @throws Exception if a port cannot be opened
	 */
	public static void main(String[] args) throws Exception {
		DispatchServer server = new DispatchServer();
		server.addListener(new DispatchListener() {
			@Override
			public void driverOnline(Driver d) {
				System.out.println(d.getName() + " is online");
			}

			@Override
			public void driverOffline(Driver d) {
				System.out.println(d.getName() + " is offline");
			}

			@Override
			public void jobChanged(Transition t) {
				System.out.println(t.job() + " is now " + t.job().getStatus() + " (" + t.event().getActor() + ")");
			}
		});
		server.getTelemetry().addListener(new TelemetryListener() {
			@Override
			public void onReading(TempReading r) {
				System.out.printf("J-%d  %.1f C%n", r.getJobId(), r.getCelsius());
			}

			@Override
			public void onExcursion(Job job, TempReading r) {
				System.out.printf("ALERT %s at %.1f C%n", job, r.getCelsius());
			}
		});
		server.start();
		System.out.println("Dispatch server listening: TCP " + server.getPort() + ", UDP "
				+ server.getTelemetryPort() + ". Press Enter to stop.");

		try (Scanner in = new Scanner(System.in)) {
			in.nextLine();
		}
		server.stop();
		System.out.println("Server stopped.");
	}
}
