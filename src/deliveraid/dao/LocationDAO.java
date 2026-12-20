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
	 * Returns every location, ordered by label.
	 *
	 * @return every location, ordered by label
	 * @throws SQLException if the query fails
	 */
	List<Location> findAll() throws SQLException;

	/**
	 * Returns the same location, now with its generated ID.
	 *
	 * @param location the location, with ID 0
	 * @return the same location, now with its generated ID
	 * @throws SQLException if the insert fails
	 */
	Location insert(Location location) throws SQLException;

	/**
	 * Update.
	 *
	 * @param location the location to update, matched by ID
	 * @throws SQLException if the update fails
	 */
	void update(Location location) throws SQLException;

	/**
	 * Delete.
	 *
	 * @param id the location to delete
	 * @throws SQLException if the delete fails
	 */
	void delete(int id) throws SQLException;

	/**
	 * Returns how many locations belong to that client.
	 *
	 * @param clientId a client
	 * @return how many locations belong to that client
	 * @throws SQLException if the query fails
	 */
	int countForClient(int clientId) throws SQLException;
}
