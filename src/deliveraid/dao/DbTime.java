/*
 * File: DbTime.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Converts dates and times to and from the ISO 8601 text stored in the
 * database. A fixed format with seconds means stored times sort and compare
 * correctly as text.
 *
 * @author James Lee
 */
final class DbTime {

	/** Stored date-time format, e.g. 2026-12-17T09:30:00. */
	private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

	private DbTime() {
	}

	/**
	 * Returns its stored text, or null.
	 *
	 * @param t a date and time, may be null
	 * @return its stored text, or null
	 */
	static String format(LocalDateTime t) {
		return t == null ? null : t.format(DATE_TIME);
	}

	/**
	 * Returns the date and time, or null.
	 *
	 * @param s stored text, may be null
	 * @return the date and time, or null
	 */
	static LocalDateTime parseDateTime(String s) {
		return s == null ? null : LocalDateTime.parse(s, DATE_TIME);
	}

	/**
	 * Returns its stored text, e.g. 2026-12-17, or null.
	 *
	 * @param d a date, may be null
	 * @return its stored text, e.g. 2026-12-17, or null
	 */
	static String format(LocalDate d) {
		return d == null ? null : d.toString();
	}

	/**
	 * Returns the date, or null.
	 *
	 * @param s stored text, may be null
	 * @return the date, or null
	 */
	static LocalDate parseDate(String s) {
		return s == null ? null : LocalDate.parse(s);
	}
}
