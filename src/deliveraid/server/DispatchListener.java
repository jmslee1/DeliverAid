/*
 * File: DispatchListener.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.server;

import deliveraid.dao.Transition;
import deliveraid.model.Driver;

/**
 * Told about what drivers do through the dispatch server (Observer). Called on
 * the server's network threads: a user interface must hand the work to its own
 * thread, e.g. with Platform.runLater.
 *
 * @author James Lee
 */
public interface DispatchListener {

	/**
	 * A driver logged in.
	 *
	 * @param driver the driver
	 */
	void driverOnline(Driver driver);

	/**
	 * A driver logged out or lost the connection.
	 *
	 * @param driver the driver
	 */
	void driverOffline(Driver driver);

	/**
	 * A driver changed a job's status.
	 *
	 * @param transition the updated job and its new custody event
	 */
	void jobChanged(Transition transition);
}
