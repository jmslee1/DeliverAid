package deliveraid.model;

/**
 * Stores the driver's ID, name, login PIN, and whether they are available for
 * jobs.
 * 
 * @author James Lee
 */
public class Driver {
	private int id;
	private String name;
	private String pin;
	private boolean active;

	/**
	 * Creates an empty driver. Fields are set through the setters.
	 */
	public Driver() {
	}

	/**
	 * Returns the driver's ID, assigned by the database.
	 *
	 * @return the driver's ID, assigned by the database
	 */
	public int getId() {
		return id;
	}

	/**
	 * Sets the driver's ID, assigned by the database.
	 *
	 * @param id the driver's ID, assigned by the database
	 */
	public void setId(int id) {
		this.id = id;
	}

	/**
	 * Returns the driver's name.
	 *
	 * @return the driver's name
	 */
	public String getName() {
		return name;
	}

	/**
	 * Sets the driver's name.
	 *
	 * @param name the driver's name
	 */
	public void setName(String name) {
		this.name = name;
	}

	/**
	 * Returns the PIN the driver logs in with.
	 *
	 * @return the PIN the driver logs in with
	 */
	public String getPin() {
		return pin;
	}

	/**
	 * Sets the PIN the driver logs in with.
	 *
	 * @param pin the PIN the driver logs in with
	 */
	public void setPin(String pin) {
		this.pin = pin;
	}

	/**
	 * Returns true if the driver is available for jobs.
	 *
	 * @return true if the driver is available for jobs
	 */
	public boolean isActive() {
		return active;
	}

	/**
	 * Sets whether the driver is available for jobs.
	 *
	 * @param active whether the driver is available for jobs
	 */
	public void setActive(boolean active) {
		this.active = active;
	}

	@Override
	public String toString() {
		return name;
	}
}
