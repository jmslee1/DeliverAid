/*
 * File: TelemetryDemo.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.demo;

import java.time.LocalDateTime;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import deliveraid.dao.ClientDAOImpl;
import deliveraid.dao.DBConnection;
import deliveraid.dao.DriverDAOImpl;
import deliveraid.dao.JobDAOImpl;
import deliveraid.dao.LocationDAOImpl;
import deliveraid.dao.TempReadingDAOImpl;
import deliveraid.model.Client;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.Location;
import deliveraid.model.TempReading;
import deliveraid.server.TelemetryListener;
import deliveraid.server.TelemetryProcessor;

/**
 * Runs the real telemetry pipeline against an in-memory database: three
 * simulated sensors submit readings for three jobs every 300 ms for five
 * seconds; the processor stores them and reports excursions; then everything
 * stops cleanly and the stored readings are counted.
 *
 * @author James Lee
 */
public final class TelemetryDemo {

	private TelemetryDemo() {
	}

	/**
	 * Runs the program.
	 *
	 * @param args not used
	 * @throws Exception if the database cannot be set up
	 */
	public static void main(String[] args) throws Exception {
		DBConnection.useDatabase(DBConnection.MEMORY_URL);
		int[] jobIds = createJobs(3);

		TelemetryProcessor processor = new TelemetryProcessor();
		processor.addListener(new TelemetryListener() {
			@Override
			public void onReading(TempReading r) {
				System.out.printf("%s  stored  J-%d  %.1f C%n", Thread.currentThread().getName(), r.getJobId(),
						r.getCelsius());
			}

			@Override
			public void onExcursion(Job job, TempReading r) {
				System.out.printf("   ALERT  %s at %.1f C, allowed %.0f to %.0f C%n", job, r.getCelsius(),
						job.getTempMin(), job.getTempMax());
			}
		});
		processor.start();

		ExecutorService sensors = Executors.newFixedThreadPool(3);
		Random random = new Random();
		long end = System.currentTimeMillis() + 5000;
		for (int i = 0; i < jobIds.length; i++) {
			int jobId = jobIds[i];
			int driverId = i + 1;
			sensors.execute(() -> {
				Thread.currentThread().setName("sensor-" + driverId);
				while (System.currentTimeMillis() < end) {
					TempReading r = new TempReading();
					r.setJobId(jobId);
					r.setDriverId(driverId);
					r.setCelsius(random.nextInt(8) == 0 ? 9.5 : 3 + random.nextDouble() * 4);
					r.setTime(LocalDateTime.now().withNano(0));
					processor.submit(r);
					try {
						Thread.sleep(300);
					} catch (InterruptedException e) {
						return;
					}
				}
			});
		}

		sensors.shutdown();
		sensors.awaitTermination(10, TimeUnit.SECONDS);
		processor.stop(5000);

		int stored = 0;
		TempReadingDAOImpl readings = new TempReadingDAOImpl();
		for (int id : jobIds) {
			stored += readings.findByJob(id).size();
		}
		System.out.println();
		System.out.println("Readings stored: " + stored + ", still queued: " + processor.pending());
	}

	/**
	 * Creates a client, two locations, drivers and jobs to attach readings to.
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

		Location a = location(c, "Front desk");
		Location b = location(c, "Main lab");

		int[] ids = new int[n];
		for (int i = 0; i < n; i++) {
			Driver d = new Driver();
			d.setName("Driver " + (i + 1));
			d.setPin("1111");
			d.setActive(true);
			new DriverDAOImpl().insert(d);

			Job j = new Job();
			j.setClientId(c.getId());
			j.setPickupLocationId(a.getId());
			j.setDropoffLocationId(b.getId());
			j.setPickupBy(LocalDateTime.now().plusHours(1));
			j.setDropoffBy(LocalDateTime.now().plusHours(2));
			j.setTempMin(2);
			j.setTempMax(8);
			ids[i] = new JobDAOImpl().insert(j, "dispatcher").job().getId();
		}
		return ids;
	}

	private static Location location(Client c, String label) throws Exception {
		Location l = new Location();
		l.setClientId(c.getId());
		l.setLabel(label);
		l.setAddress("123 Main St");
		l.setLat(45.40);
		l.setLon(-75.69);
		return new LocationDAOImpl().insert(l);
	}
}
