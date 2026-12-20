/*
 * File: CustodyEventDAOImpl.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import deliveraid.model.CustodyEvent;

/**
 * SQLite implementation of {@link CustodyEventDAO}.
 *
 * @author James Lee
 */
public class CustodyEventDAOImpl implements CustodyEventDAO {

	/** Columns read for every event query. */
	private static final String COLUMNS = "id, job_id, type, time, actor, note";

	/**
	 * Creates a DAO that uses the shared {@link DBConnection}.
	 */
	public CustodyEventDAOImpl() {
	}

	@Override
	public List<CustodyEvent> findAll() throws SQLException {
		return query("SELECT " + COLUMNS + " FROM custody_event ORDER BY time, id", null);
	}

	@Override
	public List<CustodyEvent> findByJob(int jobId) throws SQLException {
		return query("SELECT " + COLUMNS + " FROM custody_event WHERE job_id = ? ORDER BY time, id", jobId);
	}

	/**
	 * Writes an event on the caller's connection, so it joins the caller's
	 * transaction.
	 *
	 * @param c     an open connection, possibly inside a transaction
	 * @param jobId the job
	 * @param type  what happened, e.g. "PICKED_UP"
	 * @param actor who did it
	 * @param note  extra detail, may be empty
	 * @return the saved event
	 * @throws SQLException if the insert fails
	 */
	CustodyEvent insert(Connection c, int jobId, String type, String actor, String note) throws SQLException {
		CustodyEvent e = new CustodyEvent();
		e.setJobId(jobId);
		e.setType(type);
		e.setTime(JobDAOImpl.now());
		e.setActor(actor);
		e.setNote(note);
		try (PreparedStatement ps = c.prepareStatement(
				"INSERT INTO custody_event (job_id, type, time, actor, note) VALUES (?, ?, ?, ?, ?)",
				Statement.RETURN_GENERATED_KEYS)) {
			ps.setInt(1, jobId);
			ps.setString(2, type);
			ps.setString(3, DbTime.format(e.getTime()));
			ps.setString(4, actor);
			ps.setString(5, note);
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				if (keys.next()) {
					e.setId(keys.getInt(1));
				}
			}
		}
		return e;
	}

	/**
	 * Runs an event query with an optional job ID parameter.
	 *
	 * @param sql   the query
	 * @param jobId the parameter, or null for none
	 * @return the events
	 * @throws SQLException if the query fails
	 */
	private List<CustodyEvent> query(String sql, Integer jobId) throws SQLException {
		List<CustodyEvent> result = new ArrayList<>();
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(sql)) {
			if (jobId != null) {
				ps.setInt(1, jobId);
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					CustodyEvent e = new CustodyEvent();
					e.setId(rs.getInt("id"));
					e.setJobId(rs.getInt("job_id"));
					e.setType(rs.getString("type"));
					e.setTime(DbTime.parseDateTime(rs.getString("time")));
					e.setActor(rs.getString("actor"));
					e.setNote(rs.getString("note"));
					result.add(e);
				}
			}
		}
		return result;
	}
}
