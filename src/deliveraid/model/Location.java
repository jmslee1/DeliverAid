package deliveraid.model;

/**
 * Stores a client's delivery address: label, street address, postal code and
 * map coordinates used for route planning.
 * 
 * @author James Lee
 */
public class Location {
	private int id;
	private int clientId;
	private String label;
	private String address;
	private String postalCode;
	private double lat;
	private double lon;

	/**
	 * Creates an empty client delivery address.
	 */
	public Location() {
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

	public String getLabel() {
		return label;
	}

	public void setLabel(String label) {
		this.label = label;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

	public String getPostalCode() {
		return postalCode;
	}

	public void setPostalCode(String postalCode) {
		this.postalCode = postalCode;
	}

	public double getLat() {
		return lat;
	}

	public void setLat(double lat) {
		this.lat = lat;
	}

	public double getLon() {
		return lon;
	}

	public void setLon(double lon) {
		this.lon = lon;
	}

	@Override
	public String toString() {
		return label;
	}

}
