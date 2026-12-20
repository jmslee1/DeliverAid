/*
 * File: ReportWriter.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.app;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import deliveraid.model.Client;
import deliveraid.model.CustodyEvent;
import deliveraid.model.Driver;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;
import deliveraid.model.Location;

/**
 * Writes the jobs to a CSV file that opens in Excel or any spreadsheet: one row
 * per job with its times, status, driver, delivery time and whether it was on
 * time.
 *
 * @author James Lee
 */
public final class ReportWriter {

	/** Column headings, in order. */
	private static final String HEADER = "Job,Client,Pickup,Drop-off,Pickup by,Drop-off by,Temp min (C),"
			+ "Temp max (C),Status,Driver,Delivered at,On time";

	private ReportWriter() {
	}

	/**
	 * Builds the report lines from the model's lists. Call on the JavaFX thread,
	 * then write the lines with {@link #write} on a background thread.
	 *
	 * @param model the console's data
	 * @return the header line and one line per job
	 */
	public static List<String> lines(DeliverAidModel model) {
		List<String> lines = new ArrayList<>();
		lines.add(HEADER);
		for (Job j : model.getJobs()) {
			Client client = model.findClient(j.getClientId());
			Location pickup = model.findLocation(j.getPickupLocationId());
			Location dropoff = model.findLocation(j.getDropoffLocationId());
			Driver driver = model.findDriver(j.getDriverId());
			LocalDateTime delivered = deliveredAt(model.getCustody(j.getId()));
			String onTime = delivered == null ? "" : (delivered.isAfter(j.getDropoffBy()) ? "No" : "Yes");

			lines.add(String.join(",",
					csv(j.toString()),
					csv(client == null ? "" : client.getName()),
					csv(pickup == null ? "" : pickup.getLabel()),
					csv(dropoff == null ? "" : dropoff.getLabel()),
					csv(String.valueOf(j.getPickupBy())),
					csv(String.valueOf(j.getDropoffBy())),
					csv(String.valueOf(j.getTempMin())),
					csv(String.valueOf(j.getTempMax())),
					csv(j.getStatus().name()),
					csv(driver == null ? "" : driver.getName()),
					csv(delivered == null ? "" : delivered.toString()),
					csv(onTime)));
		}
		return lines;
	}

	/**
	 * The figures for an end-of-shift summary.
	 *
	 * @param delivered jobs delivered on the day
	 * @param onTime    of those, how many by their drop-off time
	 * @param open      jobs not yet delivered, whatever their date
	 */
	public record ShiftSummary(int delivered, int onTime, List<Job> open) {
	}

	/**
	 * Counts the day's deliveries and the jobs still open. Call on the JavaFX
	 * thread.
	 *
	 * @param model the console's data
	 * @param day   the shift's date
	 * @return the summary
	 */
	public static ShiftSummary summary(DeliverAidModel model, LocalDate day) {
		int delivered = 0;
		int onTime = 0;
		List<Job> open = new ArrayList<>();
		for (Job j : model.getJobs()) {
			if (j.getStatus().isOpen()) {
				open.add(j);
				continue;
			}
			LocalDateTime at = deliveredAt(model.getCustody(j.getId()));
			if (at != null && at.toLocalDate().equals(day)) {
				delivered++;
				if (!at.isAfter(j.getDropoffBy())) {
					onTime++;
				}
			}
		}
		return new ShiftSummary(delivered, onTime, List.copyOf(open));
	}

	/**
	 * Writes report lines to a file as UTF-8, replacing the file if it exists.
	 *
	 * @param file  where to write
	 * @param lines the lines from {@link #lines}
	 * @throws IOException if the file cannot be written
	 */
	public static void write(Path file, List<String> lines) throws IOException {
		Files.write(file, lines, StandardCharsets.UTF_8);
	}

	/**
	 * Returns when the job was delivered, or null if it has not been.
	 *
	 * @param events a job's custody trail
	 * @return when the job was delivered, or null if it has not been
	 */
	private static LocalDateTime deliveredAt(List<CustodyEvent> events) {
		for (CustodyEvent e : events) {
			if (JobStatus.DELIVERED.name().equals(e.getType())) {
				return e.getTime();
			}
		}
		return null;
	}

	/**
	 * Makes a value safe for a CSV cell: a value containing a comma, quote or line
	 * break is wrapped in quotes, with any quote inside doubled.
	 *
	 * @param value the cell value
	 * @return the CSV-safe value
	 */
	static String csv(String value) {
		if (value == null) {
			return "";
		}
		if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
			return "\"" + value.replace("\"", "\"\"") + "\"";
		}
		return value;
	}
}
