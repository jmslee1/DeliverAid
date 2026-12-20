package deliveraid.model;

/**
 * Stores a client's ID, name, type (clinic, lab or pharmacy) and phone number.
 * 
 * @author James Lee
 */
public class Client {
	private int id;
	private String name;
	private String type;
	private String phone;

	/**
	 * Creates an empty client. Fields are set through the setters.
	 */
	public Client() {
	}

	/**
	 * Returns the client's ID, assigned by the database.
	 *
	 * @return the client's ID, assigned by the database
	 */
	public int getId() {
		return id;
	}

	/**
	 * Sets the client's ID, assigned by the database.
	 *
	 * @param id the client's ID, assigned by the database
	 */
	public void setId(int id) {
		this.id = id;
	}

	/**
	 * Returns the client's name.
	 *
	 * @return the client's name
	 */
	public String getName() {
		return name;
	}

	/**
	 * Sets the client's name.
	 *
	 * @param name the client's name
	 */
	public void setName(String name) {
		this.name = name;
	}

	/**
	 * Returns the client type: Clinic, Lab or Pharmacy.
	 *
	 * @return the client type: Clinic, Lab or Pharmacy
	 */
	public String getType() {
		return type;
	}

	/**
	 * Sets the client type: Clinic, Lab or Pharmacy.
	 *
	 * @param type the client type: Clinic, Lab or Pharmacy
	 */
	public void setType(String type) {
		this.type = type;
	}

	/**
	 * Returns the client's phone number.
	 *
	 * @return the client's phone number
	 */
	public String getPhone() {
		return phone;
	}

	/**
	 * Sets the client's phone number.
	 *
	 * @param phone the client's phone number
	 */
	public void setPhone(String phone) {
		this.phone = phone;
	}

	@Override
	public String toString() {
		return name;
	}
}
