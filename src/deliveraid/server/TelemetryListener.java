/*
 * File: TelemetryListener.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.server;

import deliveraid.model.Job;
import deliveraid.model.TempReading;

/**
 * Told about readings as the telemetry processor stores them (Observer). Called
 * on the processor's worker thread: a user interface must hand the work to its
 * own thread, e.g. with Platform.runLater.
 *
 * @author James Lee
 */
public interface TelemetryListener {

	/**
	 * A reading was stored.
	 *
	 * @param reading the reading
	 */
	void onReading(TempReading reading);

	/**
	 * A stored reading was outside its job's allowed range.
	 *
	 * @param job     the job
	 * @param reading the reading
	 */
	void onExcursion(Job job, TempReading reading);
}
