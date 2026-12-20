/*
 * File: CustodyEventDAO.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

import java.sql.SQLException;
import java.util.List;

import deliveraid.model.CustodyEvent;

/**
 * Loads custody events. Events are written only by {@link JobDAO}, inside the
 * transaction that changes the job.
 *
 * @author James Lee
 */
public interface CustodyEventDAO {

	/**
	 * Returns every custody event, oldest first.
	 *
	 * @return every custody event, oldest first
	 * @throws SQLException if the query fails
	 */
	List<CustodyEvent> findAll() throws SQLException;

	/**
	 * Returns that job's events, oldest first.
	 *
	 * @param jobId a job
	 * @return that job's events, oldest first
	 * @throws SQLException if the query fails
	 */
	List<CustodyEvent> findByJob(int jobId) throws SQLException;
}
