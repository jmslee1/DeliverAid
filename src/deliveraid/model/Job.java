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

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public int getClientId() {
		return clientId;
	}

	public void setClientId(int clientId) {
		this.clientId = clientId;
	}

	public int getPickupLocationId() {
		return pickupLocationId;
	}

	public void setPickupLocationId(int pickupLocationId) {
		this.pickupLocationId = pickupLocationId;
	}

	public int getDropoffLocationId() {
		return dropoffLocationId;
	}

	public void setDropoffLocationId(int dropoffLocationId) {
		this.dropoffLocationId = dropoffLocationId;
	}

	public LocalDateTime getPickupBy() {
		return pickupBy;
	}

	public void setPickupBy(LocalDateTime pickupBy) {
		this.pickupBy = pickupBy;
	}

	public LocalDateTime getDropoffBy() {
		return dropoffBy;
	}

	public void setDropoffBy(LocalDateTime dropoffBy) {
		this.dropoffBy = dropoffBy;
	}

	public double getTempMin() {
		return tempMin;
	}

	public void setTempMin(double tempMin) {
		this.tempMin = tempMin;
	}

	public double getTempMax() {
		return tempMax;
	}

	public void setTempMax(double tempMax) {
		this.tempMax = tempMax;
	}

	public LocalDate getTdgExpiry() {
		return tdgExpiry;
	}

	public void setTdgExpiry(LocalDate tdgExpiry) {
		this.tdgExpiry = tdgExpiry;
	}

	public JobStatus getStatus() {
		return status;
	}

	public void setStatus(JobStatus status) {
		this.status = status;
	}

	public Integer getDriverId() {
		return driverId;
	}

	public void setDriverId(Integer driverId) {
		this.driverId = driverId;
	}

	@Override
	public String toString() {
		return "J-" + id;
	}
}
