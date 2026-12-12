package deliveraid.model;

import java.time.LocalDateTime;

/**
 * Records a temperature sample sent by the driver's sensor during a job.
 * @author James Lee
 */
public class TempReading {
	private int id;
	private int jobId;
	private int driverId;
	private double celsius;
	private LocalDateTime time;

	/**
	 * Creates an empty temperature reading. Fields are set through the setters.
	 */
	public TempReading() {
	}

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public int getJobId() {
		return jobId;
	}

	public void setJobId(int jobId) {
		this.jobId = jobId;
	}

	public int getDriverId() {
		return driverId;
	}

	public void setDriverId(int driverId) {
		this.driverId = driverId;
	}

	public double getCelsius() {
		return celsius;
	}

	public void setCelsius(double celsius) {
		this.celsius = celsius;
	}

	public LocalDateTime getTime() {
		return time;
	}

	public void setTime(LocalDateTime time) {
		this.time = time;
	}

	@Override
	public String toString() {
		return celsius + " °C at " + time;
	}
}
