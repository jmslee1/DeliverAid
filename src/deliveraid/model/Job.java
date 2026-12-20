package deliveraid.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Represents one delivery.
 * 
 * @author James Lee
 */
public class Job {
	private int id;
	private int clientId;
	private int pickupLocationId;
	private int dropoffLocationId;
	private LocalDateTime pickupBy;
	private LocalDateTime dropoffBy;
	private double tempMin;
	private double tempMax;
	private LocalDate tdgExpiry;
	private JobStatus status;
	private Integer driverId;

	/**
	 * Creates a new job in the REQUESTED state. Other fields are set through the
	 * setters.
	 */
	public Job() {
		status = JobStatus.REQUESTED;
	}

	/**
	 * Returns the job's ID, assigned by the database and shown as J-id.
	 *
	 * @return the job's ID, assigned by the database and shown as J-id
	 */
	public int getId() {
		return id;
	}

	/**
	 * Sets the job's ID, assigned by the database and shown as J-id.
	 *
	 * @param id the job's ID, assigned by the database and shown as J-id
	 */
	public void setId(int id) {
		this.id = id;
	}

	/**
	 * Returns the ID of the client the job is for.
	 *
	 * @return the ID of the client the job is for
	 */
	public int getClientId() {
		return clientId;
	}

	/**
	 * Sets the ID of the client the job is for.
	 *
	 * @param clientId the ID of the client the job is for
	 */
	public void setClientId(int clientId) {
		this.clientId = clientId;
	}

	/**
	 * Returns the ID of the pickup location.
	 *
	 * @return the ID of the pickup location
	 */
	public int getPickupLocationId() {
		return pickupLocationId;
	}

	/**
	 * Sets the ID of the pickup location.
	 *
	 * @param pickupLocationId the ID of the pickup location
	 */
	public void setPickupLocationId(int pickupLocationId) {
		this.pickupLocationId = pickupLocationId;
	}

	/**
	 * Returns the ID of the drop-off location.
	 *
	 * @return the ID of the drop-off location
	 */
	public int getDropoffLocationId() {
		return dropoffLocationId;
	}

	/**
	 * Sets the ID of the drop-off location.
	 *
	 * @param dropoffLocationId the ID of the drop-off location
	 */
	public void setDropoffLocationId(int dropoffLocationId) {
		this.dropoffLocationId = dropoffLocationId;
	}

	/**
	 * Returns the latest pickup time.
	 *
	 * @return the latest pickup time
	 */
	public LocalDateTime getPickupBy() {
		return pickupBy;
	}

	/**
	 * Sets the latest pickup time.
	 *
	 * @param pickupBy the latest pickup time
	 */
	public void setPickupBy(LocalDateTime pickupBy) {
		this.pickupBy = pickupBy;
	}

	/**
	 * Returns the latest drop-off time.
	 *
	 * @return the latest drop-off time
	 */
	public LocalDateTime getDropoffBy() {
		return dropoffBy;
	}

	/**
	 * Sets the latest drop-off time.
	 *
	 * @param dropoffBy the latest drop-off time
	 */
	public void setDropoffBy(LocalDateTime dropoffBy) {
		this.dropoffBy = dropoffBy;
	}

	/**
	 * Returns the lowest allowed temperature, in degrees Celsius.
	 *
	 * @return the lowest allowed temperature, in degrees Celsius
	 */
	public double getTempMin() {
		return tempMin;
	}

	/**
	 * Sets the lowest allowed temperature, in degrees Celsius.
	 *
	 * @param tempMin the lowest allowed temperature, in degrees Celsius
	 */
	public void setTempMin(double tempMin) {
		this.tempMin = tempMin;
	}

	/**
	 * Returns the highest allowed temperature, in degrees Celsius.
	 *
	 * @return the highest allowed temperature, in degrees Celsius
	 */
	public double getTempMax() {
		return tempMax;
	}

	/**
	 * Sets the highest allowed temperature, in degrees Celsius.
	 *
	 * @param tempMax the highest allowed temperature, in degrees Celsius
	 */
	public void setTempMax(double tempMax) {
		this.tempMax = tempMax;
	}

	/**
	 * Returns the Transportation of Dangerous Goods (TDG) expiry date, or null if the job has none.
	 *
	 * @return the Transportation of Dangerous Goods (TDG) expiry date, or null if the job has none
	 */
	public LocalDate getTdgExpiry() {
		return tdgExpiry;
	}

	/**
	 * Sets the Transportation of Dangerous Goods (TDG) expiry date, or null if the job has none.
	 *
	 * @param tdgExpiry the Transportation of Dangerous Goods (TDG) expiry date, or null if the job has none
	 */
	public void setTdgExpiry(LocalDate tdgExpiry) {
		this.tdgExpiry = tdgExpiry;
	}

	/**
	 * Returns the job's place in its lifecycle.
	 *
	 * @return the job's place in its lifecycle
	 */
	public JobStatus getStatus() {
		return status;
	}

	/**
	 * Sets the job's place in its lifecycle.
	 *
	 * @param status the job's place in its lifecycle
	 */
	public void setStatus(JobStatus status) {
		this.status = status;
	}

	/**
	 * Returns the ID of the assigned driver, or null if no driver is assigned.
	 *
	 * @return the ID of the assigned driver, or null if no driver is assigned
	 */
	public Integer getDriverId() {
		return driverId;
	}

	/**
	 * Sets the ID of the assigned driver, or null if no driver is assigned.
	 *
	 * @param driverId the ID of the assigned driver, or null if no driver is assigned
	 */
	public void setDriverId(Integer driverId) {
		this.driverId = driverId;
	}

	@Override
	public String toString() {
		return "J-" + id;
	}
}
