/*
 * File: LocationDAO.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

import java.sql.SQLException;
import java.util.List;

import deliveraid.model.Location;

/**
 * Stores and loads locations.
 *
 * @author James Lee
 */
public interface LocationDAO {

	/**
	 * @return every location, ordered by label
	 * @throws SQLException if the query fails
	 */
	List<Location> findAll() throws SQLException;

	/**
	 * @param location the location, with ID 0
	 * @return the same location, now with its generated ID
	 * @throws SQLException if the insert fails
	 */
	Location insert(Location location) throws SQLException;

	/**
	 * @param location the location to update, matched by ID
	 * @throws SQLException if the update fails
	 */
	void update(Location location) throws SQLException;

	/**
	 * @param id the location to delete
	 * @throws SQLException if the delete fails
	 */
	void delete(int id) throws SQLException;

	/**
	 * @param clientId a client
	 * @return how many locations belong to that client
	 * @throws SQLException if the query fails
	 */
	int countForClient(int clientId) throws SQLException;
}
