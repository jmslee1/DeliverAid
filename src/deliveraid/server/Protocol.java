/*
 * File: Protocol.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.server;

import java.util.StringJoiner;

/**
 * The messages the dispatch server and the driver app exchange.
 * <p>
 * Over TCP (port {@value #PORT}) each message is one line of UTF-8 text: a
 * command word, then fields, separated by tabs. Every message is validated on
 * arrival: a wrong command or field count is refused, never guessed at. Over UDP (port
 * {@value #TELEMETRY_PORT}) each datagram holds one temperature reading in the
 * same format.
 *
 * <pre>
 * Driver to server (TCP)
 *   HELLO  driverId  pin                 log in; must be the first line
 *   EVENT  jobId  status  note           PICKED_UP, DELIVERED or EXCEPTION
 *   BYE                                  log out
 *
 * Server to driver (TCP)
 *   WELCOME  driverName                  login accepted
 *   DENIED   reason                      login refused; the server then hangs up
 *   ASSIGN   id status pickupBy dropoffBy tempMin tempMax
 *            pickupLabel pickupAddress dropoffLabel dropoffAddress
 *                                        a job assigned to the driver: add it to
 *                                        the list, or update it if already there
 *   REMOVE   jobId                       a job to take off the list
 *   ACK      jobId  status               an EVENT was recorded
 *   ERR      reason                      an EVENT was refused
 *   ALERT    jobId  celsius  min  max    a reading was out of range
 *
 * Driver to server (UDP)
 *   TELEMETRY  driverId  jobId  celsius
 * </pre>
 *
 * @author James Lee
 */
public final class Protocol {

	/** TCP port for logins, jobs and events. */
	public static final int PORT = 5050;

	/** UDP port for temperature readings. */
	public static final int TELEMETRY_PORT = 5051;

	/** Separates the fields of a message. */
	public static final String SEP = "\t";

	/** Log in. */
	public static final String HELLO = "HELLO";

	/** Report a pickup, delivery or exception. */
	public static final String EVENT = "EVENT";

	/** Log out. */
	public static final String BYE = "BYE";

	/** Login accepted. */
	public static final String WELCOME = "WELCOME";

	/** Login refused. */
	public static final String DENIED = "DENIED";

	/** A job assigned to the driver, to add or update. */
	public static final String ASSIGN = "ASSIGN";

	/** A job to take off the driver's list. */
	public static final String REMOVE = "REMOVE";

	/** An event was recorded. */
	public static final String ACK = "ACK";

	/** An event was refused. */
	public static final String ERR = "ERR";

	/** A reading was out of range. */
	public static final String ALERT = "ALERT";

	/** A temperature reading (UDP). */
	public static final String TELEMETRY = "TELEMETRY";

	private Protocol() {
	}

	/**
	 * Builds one message from a command and its fields. Tabs and line breaks
	 * inside a field become spaces, so a field can never split the message.
	 *
	 * @param command the command word
	 * @param fields  the fields, turned into text with {@code String.valueOf}
	 * @return the message, without a line ending
	 */
	public static String line(String command, Object... fields) {
		StringJoiner joiner = new StringJoiner(SEP);
		joiner.add(command);
		for (Object field : fields) {
			joiner.add(String.valueOf(field == null ? "" : field).replaceAll("[\\t\\r\\n]", " "));
		}
		return joiner.toString();
	}

	/**
	 * Splits a message into its command and fields.
	 *
	 * @param message one message
	 * @return the command at index 0, then the fields; empty fields are kept
	 */
	public static String[] fields(String message) {
		return message.split(SEP, -1);
	}
}
