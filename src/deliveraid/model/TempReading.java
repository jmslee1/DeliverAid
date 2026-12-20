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

	/**
	 * Returns the reading's ID, assigned by the database.
	 *
	 * @return the reading's ID, assigned by the database
	 */
	public int getId() {
		return id;
	}

	/**
	 * Sets the reading's ID, assigned by the database.
	 *
	 * @param id the reading's ID, assigned by the database
	 */
	public void setId(int id) {
		this.id = id;
	}

	/**
	 * Returns the ID of the job whose cooler was measured.
	 *
	 * @return the ID of the job whose cooler was measured
	 */
	public int getJobId() {
		return jobId;
	}

	/**
	 * Sets the ID of the job whose cooler was measured.
	 *
	 * @param jobId the ID of the job whose cooler was measured
	 */
	public void setJobId(int jobId) {
		this.jobId = jobId;
	}

	/**
	 * Returns the ID of the driver whose sensor sent the reading.
	 *
	 * @return the ID of the driver whose sensor sent the reading
	 */
	public int getDriverId() {
		return driverId;
	}

	/**
	 * Sets the ID of the driver whose sensor sent the reading.
	 *
	 * @param driverId the ID of the driver whose sensor sent the reading
	 */
	public void setDriverId(int driverId) {
		this.driverId = driverId;
	}

	/**
	 * Returns the temperature, in degrees Celsius.
	 *
	 * @return the temperature, in degrees Celsius
	 */
	public double getCelsius() {
		return celsius;
	}

	/**
	 * Sets the temperature, in degrees Celsius.
	 *
	 * @param celsius the temperature, in degrees Celsius
	 */
	public void setCelsius(double celsius) {
		this.celsius = celsius;
	}

	/**
	 * Returns when the reading was taken.
	 *
	 * @return when the reading was taken
	 */
	public LocalDateTime getTime() {
		return time;
	}

	/**
	 * Sets when the reading was taken.
	 *
	 * @param time when the reading was taken
	 */
	public void setTime(LocalDateTime time) {
		this.time = time;
	}

	@Override
	public String toString() {
		return celsius + " °C at " + time;
	}
}
