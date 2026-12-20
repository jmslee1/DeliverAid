/*
 * File: ProducerConsumerDemo.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.demo;

/**
 * Runs three simulated sensors and one writer on a small shared buffer for five
 * seconds, then stops every thread cleanly.
 *
 * @author James Lee
 */
public final class ProducerConsumerDemo {

	private ProducerConsumerDemo() {
	}

	/**
	 * Runs the program.
	 *
	 * @param args not used
	 * @throws InterruptedException if the main thread is interrupted
	 */
	public static void main(String[] args) throws InterruptedException {
		TelemetryBuffer buffer = new TelemetryBuffer(4);

		ReadingWriter writer = new ReadingWriter(buffer);
		writer.setPriority(Thread.NORM_PRIORITY);
		writer.start();

		SensorSimulator[] sensors = new SensorSimulator[3];
		Thread[] sensorThreads = new Thread[3];
		for (int i = 0; i < sensors.length; i++) {
			sensors[i] = new SensorSimulator(buffer, i + 1, 400);
			sensorThreads[i] = new Thread(sensors[i], "sensor-" + (i + 1));
			sensorThreads[i].setPriority(Thread.MIN_PRIORITY);
			sensorThreads[i].start();
		}

		Thread.sleep(5000);

		for (SensorSimulator s : sensors) {
			s.stop();
		}
		for (Thread t : sensorThreads) {
			t.join();
		}
		writer.shutdown();
		writer.join();

		System.out.println("All threads stopped; still alive: writer=" + writer.isAlive());
	}
}
