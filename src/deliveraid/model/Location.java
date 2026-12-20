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

	/**
	 * Returns the location's ID, assigned by the database.
	 *
	 * @return the location's ID, assigned by the database
	 */
	public int getId() {
		return id;
	}

	/**
	 * Sets the location's ID, assigned by the database.
	 *
	 * @param id the location's ID, assigned by the database
	 */
	public void setId(int id) {
		this.id = id;
	}

	/**
	 * Returns the ID of the client this location belongs to.
	 *
	 * @return the ID of the client this location belongs to
	 */
	public int getClientId() {
		return clientId;
	}

	/**
	 * Sets the ID of the client this location belongs to.
	 *
	 * @param clientId the ID of the client this location belongs to
	 */
	public void setClientId(int clientId) {
		this.clientId = clientId;
	}

	/**
	 * Returns the location's short name, e.g. Front desk.
	 *
	 * @return the location's short name, e.g. Front desk
	 */
	public String getLabel() {
		return label;
	}

	/**
	 * Sets the location's short name, e.g. Front desk.
	 *
	 * @param label the location's short name, e.g. Front desk
	 */
	public void setLabel(String label) {
		this.label = label;
	}

	/**
	 * Returns the street address.
	 *
	 * @return the street address
	 */
	public String getAddress() {
		return address;
	}

	/**
	 * Sets the street address.
	 *
	 * @param address the street address
	 */
	public void setAddress(String address) {
		this.address = address;
	}

	/**
	 * Returns the postal code.
	 *
	 * @return the postal code
	 */
	public String getPostalCode() {
		return postalCode;
	}

	/**
	 * Sets the postal code.
	 *
	 * @param postalCode the postal code
	 */
	public void setPostalCode(String postalCode) {
		this.postalCode = postalCode;
	}

	/**
	 * Returns the latitude, in decimal degrees.
	 *
	 * @return the latitude, in decimal degrees
	 */
	public double getLat() {
		return lat;
	}

	/**
	 * Sets the latitude, in decimal degrees.
	 *
	 * @param lat the latitude, in decimal degrees
	 */
	public void setLat(double lat) {
		this.lat = lat;
	}

	/**
	 * Returns the longitude, in decimal degrees.
	 *
	 * @return the longitude, in decimal degrees
	 */
	public double getLon() {
		return lon;
	}

	/**
	 * Sets the longitude, in decimal degrees.
	 *
	 * @param lon the longitude, in decimal degrees
	 */
	public void setLon(double lon) {
		this.lon = lon;
	}

	@Override
	public String toString() {
		return label;
	}

}
