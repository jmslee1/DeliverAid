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

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	@Override
	public String toString() {
		return name;
	}
}
