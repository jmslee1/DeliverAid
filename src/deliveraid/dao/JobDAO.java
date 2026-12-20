/*
 * File: JobDAO.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

import java.sql.SQLException;
import java.util.List;

import deliveraid.model.DeliverAidException;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;

/**
 * Stores and loads jobs. Every status change writes a custody event in the same
 * transaction, so a job's status and its custody trail always agree.
 *
 * @author James Lee
 */
public interface JobDAO {

	/**
	 * Returns every job, ordered by pickup time.
	 *
	 * @return every job, ordered by pickup time
	 * @throws SQLException if the query fails
	 */
	List<Job> findAll() throws SQLException;

	/**
	 * Returns the job, or null if there is none.
	 *
	 * @param id a job ID
	 * @return the job, or null if there is none
	 * @throws SQLException if the query fails
	 */
	Job findById(int id) throws SQLException;

	/**
	 * Inserts a new job as REQUESTED and writes its first custody event, in one
	 * transaction.
	 *
	 * @param job   the job, with ID 0
	 * @param actor who created it
	 * @return the saved job and its REQUESTED event
	 * @throws SQLException if either insert fails; nothing is saved
	 */
	Transition insert(Job job, String actor) throws SQLException;

	/**
	 * Updates a job's editable fields: client, locations, times, temperature
	 * range and TDG expiry. Status and driver change only through
	 * {@link #advance}.
	 *
	 * @param job the job to update, matched by ID
	 * @return the job as now stored
	 * @throws SQLException if the update fails
	 */
	Job update(Job job) throws SQLException;

	/**
	 * Deletes a job and, through ON DELETE CASCADE, its custody events and
	 * temperature readings.
	 *
	 * @param id the job to delete
	 * @throws SQLException if the delete fails
	 */
	void delete(int id) throws SQLException;

	/**
	 * Moves a job to a new status and writes a custody event, in one
	 * transaction. Moving to ASSIGNED sets the driver; a job already ASSIGNED may
	 * be given to another driver.
	 *
	 * @param jobId    the job
	 * @param next     the new status
	 * @param driverId the driver, required when moving to ASSIGNED; otherwise null
	 * @param actor    who made the change
	 * @param note     extra detail for the custody trail, may be empty
	 * @return the updated job and the event written
	 * @throws DeliverAidException if the job does not exist or the move is not
	 *                             allowed; nothing changes
	 * @throws SQLException        if the database fails; nothing changes
	 */
	Transition advance(int jobId, JobStatus next, Integer driverId, String actor, String note)
			throws DeliverAidException, SQLException;

	/**
	 * Returns how many jobs are for that client.
	 *
	 * @param clientId a client
	 * @return how many jobs are for that client
	 * @throws SQLException if the query fails
	 */
	int countForClient(int clientId) throws SQLException;

	/**
	 * Returns how many jobs pick up from or drop off at that location.
	 *
	 * @param locationId a location
	 * @return how many jobs pick up from or drop off at that location
	 * @throws SQLException if the query fails
	 */
	int countForLocation(int locationId) throws SQLException;

	/**
	 * Returns how many jobs not yet delivered are assigned to that driver.
	 *
	 * @param driverId a driver
	 * @return how many jobs not yet delivered are assigned to that driver
	 * @throws SQLException if the query fails
	 */
	int countOpenForDriver(int driverId) throws SQLException;

	/**
	 * Ranks drivers by deliveries made on time, best first.
	 *
	 * @return one score per driver who has delivered at least one job
	 * @throws SQLException if the query fails
	 */
	List<DriverScore> onTimeRanking() throws SQLException;
}
