package deliveraid.model;

/**
 * Stores the driver's ID, name, login PIN, vehicle type and whether they are available for jobs.
 * @author James Lee
 */
public class Driver {
	private int id;
	private String name;
	private String pin;
	private String vehicle;
	private boolean active;

	/**
	 * Creates an empty driver. Fields are set through the setters.
	 */
	public Driver() {	
	}

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getPin() {
		return pin;
	}

	public void setPin(String pin) {
		this.pin = pin;
	}

	public String getVehicle() {
		return vehicle;
	}

	public void setVehicle(String vehicle) {
		this.vehicle = vehicle;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	@Override
	public String toString() {
		return name;
	}
}
