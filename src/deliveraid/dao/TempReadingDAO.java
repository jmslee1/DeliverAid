/*
 * File: TempReadingDAO.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

import java.sql.SQLException;
import java.util.List;

import deliveraid.model.TempReading;

/**
 * Stores and loads temperature readings from drivers' sensors.
 *
 * @author James Lee
 */
public interface TempReadingDAO {

	/**
	 * Returns the same reading, now with its generated ID.
	 *
	 * @param reading the reading, with ID 0
	 * @return the same reading, now with its generated ID
	 * @throws SQLException if the insert fails
	 */
	TempReading insert(TempReading reading) throws SQLException;

	/**
	 * Returns that job's readings, oldest first.
	 *
	 * @param jobId a job
	 * @return that job's readings, oldest first
	 * @throws SQLException if the query fails
	 */
	List<TempReading> findByJob(int jobId) throws SQLException;

	/**
	 * Returns the job's most recent reading, or null if it has none.
	 *
	 * @param jobId a job
	 * @return the job's most recent reading, or null if it has none
	 * @throws SQLException if the query fails
	 */
	TempReading latestForJob(int jobId) throws SQLException;
}
