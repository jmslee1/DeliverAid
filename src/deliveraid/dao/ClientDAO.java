/*
 * File: ClientDAO.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

import java.sql.SQLException;
import java.util.List;

import deliveraid.model.Client;

/**
 * Stores and loads clients.
 *
 * @author James Lee
 */
public interface ClientDAO {

	/**
	 * Returns every client, ordered by name.
	 *
	 * @return every client, ordered by name
	 * @throws SQLException if the query fails
	 */
	List<Client> findAll() throws SQLException;

	/**
	 * Inserts a new client and sets its generated ID.
	 *
	 * @param client the client, with ID 0
	 * @return the same client, now with its ID
	 * @throws SQLException if the insert fails
	 */
	Client insert(Client client) throws SQLException;

	/**
	 * Update.
	 *
	 * @param client the client to update, matched by ID
	 * @throws SQLException if the update fails
	 */
	void update(Client client) throws SQLException;

	/**
	 * Delete.
	 *
	 * @param id the client to delete
	 * @throws SQLException if the delete fails
	 */
	void delete(int id) throws SQLException;
}
