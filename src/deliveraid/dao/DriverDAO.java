/*
 * File: DriverDAO.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

import java.sql.SQLException;
import java.util.List;

import deliveraid.model.Driver;

/**
 * Stores and loads drivers.
 *
 * @author James Lee
 */
public interface DriverDAO {

	/**
	 * Returns every driver, ordered by name.
	 *
	 * @return every driver, ordered by name
	 * @throws SQLException if the query fails
	 */
	List<Driver> findAll() throws SQLException;

	/**
	 * Returns the driver, or null if there is none.
	 *
	 * @param id a driver ID
	 * @return the driver, or null if there is none
	 * @throws SQLException if the query fails
	 */
	Driver findById(int id) throws SQLException;

	/**
	 * Returns the same driver, now with its generated ID.
	 *
	 * @param driver the driver, with ID 0
	 * @return the same driver, now with its generated ID
	 * @throws SQLException if the insert fails
	 */
	Driver insert(Driver driver) throws SQLException;

	/**
	 * Update.
	 *
	 * @param driver the driver to update, matched by ID
	 * @throws SQLException if the update fails
	 */
	void update(Driver driver) throws SQLException;

	/**
	 * Delete.
	 *
	 * @param id the driver to delete
	 * @throws SQLException if the delete fails
	 */
	void delete(int id) throws SQLException;
}
