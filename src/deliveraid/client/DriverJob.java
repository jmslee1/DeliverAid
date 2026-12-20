/*
 * File: DriverJob.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.client;

import java.time.LocalDateTime;

import deliveraid.model.JobStatus;
import deliveraid.server.Protocol;

/**
 * One job on the driver's list, as the dispatch server describes it in an ASSIGN
 * message. Immutable: the server sends a new ASSIGN message whenever the job
 * changes.
 *
 * @param id             job ID
 * @param status         current status
 * @param pickupBy       latest pickup time
 * @param dropoffBy      latest drop-off time
 * @param tempMin        lowest allowed temperature
 * @param tempMax        highest allowed temperature
 * @param pickupLabel    pickup place name
 * @param pickupAddress  pickup street address
 * @param dropoffLabel   drop-off place name
 * @param dropoffAddress drop-off street address
 * @author James Lee
 */
public record DriverJob(int id, JobStatus status, LocalDateTime pickupBy, LocalDateTime dropoffBy, double tempMin,
		double tempMax, String pickupLabel, String pickupAddress, String dropoffLabel, String dropoffAddress) {

	/**
	 * Reads an ASSIGN message.
	 *
	 * @param f the message split into fields, with "ASSIGN" at index 0
	 * @return the job
	 * @throws IllegalArgumentException if the message is not a valid ASSIGN message
	 */
	public static DriverJob parse(String[] f) {
		if (f.length != 11 || !Protocol.ASSIGN.equals(f[0])) {
			throw new IllegalArgumentException("Not an ASSIGN message");
		}
		return new DriverJob(Integer.parseInt(f[1]), JobStatus.valueOf(f[2]), LocalDateTime.parse(f[3]),
				LocalDateTime.parse(f[4]), Double.parseDouble(f[5]), Double.parseDouble(f[6]), f[7], f[8], f[9],
				f[10]);
	}

	/** @return the text shown in the job list, e.g. "J-101  Front desk to Main lab" */
	@Override
	public String toString() {
		return "J-" + id + "  " + pickupLabel + " to " + dropoffLabel;
	}
}
