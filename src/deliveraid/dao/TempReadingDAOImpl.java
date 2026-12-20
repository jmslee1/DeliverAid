/*
 * File: TempReadingDAOImpl.java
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

import deliveraid.model.TempReading;

/**
 * SQLite implementation of {@link TempReadingDAO}.
 *
 * @author James Lee
 */
public class TempReadingDAOImpl implements TempReadingDAO {

	/** Columns read for every reading query. */
	private static final String COLUMNS = "id, job_id, driver_id, celsius, time";

	/**
	 * Creates a DAO that uses the shared {@link DBConnection}.
	 */
	public TempReadingDAOImpl() {
	}

	@Override
	public TempReading insert(TempReading r) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(
						"INSERT INTO temp_reading (job_id, driver_id, celsius, time) VALUES (?, ?, ?, ?)",
						Statement.RETURN_GENERATED_KEYS)) {
			ps.setInt(1, r.getJobId());
			ps.setInt(2, r.getDriverId());
			ps.setDouble(3, r.getCelsius());
			ps.setString(4, DbTime.format(r.getTime()));
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				if (keys.next()) {
					r.setId(keys.getInt(1));
				}
			}
		}
		return r;
	}

	@Override
	public List<TempReading> findByJob(int jobId) throws SQLException {
		List<TempReading> result = new ArrayList<>();
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(
						"SELECT " + COLUMNS + " FROM temp_reading WHERE job_id = ? ORDER BY time, id")) {
			ps.setInt(1, jobId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					result.add(read(rs));
				}
			}
		}
		return result;
	}

	@Override
	public TempReading latestForJob(int jobId) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(
						"SELECT " + COLUMNS + " FROM temp_reading WHERE job_id = ? ORDER BY time DESC, id DESC LIMIT 1")) {
			ps.setInt(1, jobId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? read(rs) : null;
			}
		}
	}

	/**
	 * Builds a reading from the current row.
	 *
	 * @param rs a result set positioned on a row
	 * @return the reading
	 * @throws SQLException if a column cannot be read
	 */
	private TempReading read(ResultSet rs) throws SQLException {
		TempReading r = new TempReading();
		r.setId(rs.getInt("id"));
		r.setJobId(rs.getInt("job_id"));
		r.setDriverId(rs.getInt("driver_id"));
		r.setCelsius(rs.getDouble("celsius"));
		r.setTime(DbTime.parseDateTime(rs.getString("time")));
		return r;
	}
}
