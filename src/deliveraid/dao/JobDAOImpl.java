/*
 * File: JobDAOImpl.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import deliveraid.model.CustodyEvent;
import deliveraid.model.DeliverAidException;
import deliveraid.model.Job;
import deliveraid.model.JobStatus;

/**
 * SQLite implementation of {@link JobDAO}.
 *
 * @author James Lee
 */
public class JobDAOImpl implements JobDAO {

	/** Error code for a status change the lifecycle does not allow. */
	public static final int ILLEGAL_MOVE = 2;

	/** Error code for a job that does not exist. */
	public static final int NOT_FOUND = 4;

	/** Columns read for every job query. */
	private static final String COLUMNS = "id, client_id, pickup_location_id, dropoff_location_id, pickup_by,"
			+ " dropoff_by, temp_min, temp_max, tdg_expiry, status, driver_id";

	/** Writes custody events inside the job transactions. */
	private final CustodyEventDAOImpl events = new CustodyEventDAOImpl();

	/**
	 * Creates a DAO that uses the shared {@link DBConnection}.
	 */
	public JobDAOImpl() {
	}

	@Override
	public List<Job> findAll() throws SQLException {
		List<Job> result = new ArrayList<>();
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM job ORDER BY pickup_by");
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				result.add(read(rs));
			}
		}
		return result;
	}

	@Override
	public Job findById(int id) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection()) {
			return findById(c, id);
		}
	}

	@Override
	public Transition insert(Job job, String actor) throws SQLException {
		String sql = "INSERT INTO job (client_id, pickup_location_id, dropoff_location_id, pickup_by, dropoff_by,"
				+ " temp_min, temp_max, tdg_expiry, status, driver_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NULL)";
		try (Connection c = DBConnection.getInstance().getConnection()) {
			c.setAutoCommit(false);
			try {
				try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
					setEditableFields(ps, job);
					ps.setString(9, JobStatus.REQUESTED.name());
					ps.executeUpdate();
					try (ResultSet keys = ps.getGeneratedKeys()) {
						if (keys.next()) {
							job.setId(keys.getInt(1));
						}
					}
				}
				job.setStatus(JobStatus.REQUESTED);
				job.setDriverId(null);
				CustodyEvent event = events.insert(c, job.getId(), JobStatus.REQUESTED.name(), actor, "");
				c.commit();
				return new Transition(job, event);
			} catch (SQLException e) {
				c.rollback();
				throw e;
			}
		}
	}

	@Override
	public Job update(Job job) throws SQLException {
		String sql = "UPDATE job SET client_id = ?, pickup_location_id = ?, dropoff_location_id = ?, pickup_by = ?,"
				+ " dropoff_by = ?, temp_min = ?, temp_max = ?, tdg_expiry = ? WHERE id = ?";
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(sql)) {
			setEditableFields(ps, job);
			ps.setInt(9, job.getId());
			ps.executeUpdate();
			return findById(c, job.getId());
		}
	}

	@Override
	public void delete(int id) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement("DELETE FROM job WHERE id = ?")) {
			ps.setInt(1, id);
			ps.executeUpdate();
		}
	}

	@Override
	public Transition advance(int jobId, JobStatus next, Integer driverId, String actor, String note)
			throws DeliverAidException, SQLException {
		try (Connection c = DBConnection.getInstance().getConnection()) {
			c.setAutoCommit(false);
			try {
				Job job = findById(c, jobId);
				if (job == null) {
					throw new DeliverAidException("err.selectJob", NOT_FOUND);
				}
				boolean reassign = job.getStatus() == JobStatus.ASSIGNED && next == JobStatus.ASSIGNED;
				if (!reassign && !job.getStatus().canMoveTo(next)) {
					throw new DeliverAidException("err.illegalMove", ILLEGAL_MOVE);
				}
				if (next == JobStatus.ASSIGNED && driverId == null) {
					throw new DeliverAidException("err.selectDriver", ILLEGAL_MOVE);
				}

				Integer newDriver = next == JobStatus.ASSIGNED ? driverId : job.getDriverId();
				try (PreparedStatement ps = c.prepareStatement("UPDATE job SET status = ?, driver_id = ? WHERE id = ?")) {
					ps.setString(1, next.name());
					if (newDriver == null) {
						ps.setNull(2, Types.INTEGER);
					} else {
						ps.setInt(2, newDriver);
					}
					ps.setInt(3, jobId);
					ps.executeUpdate();
				}
				CustodyEvent event = events.insert(c, jobId, next.name(), actor, note == null ? "" : note);

				c.commit();
				return new Transition(findById(c, jobId), event);
			} catch (SQLException | DeliverAidException e) {
				c.rollback();
				throw e;
			}
		}
	}

	@Override
	public int countForClient(int clientId) throws SQLException {
		return count("SELECT COUNT(*) FROM job WHERE client_id = ?", clientId);
	}

	@Override
	public int countForLocation(int locationId) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(
						"SELECT COUNT(*) FROM job WHERE pickup_location_id = ? OR dropoff_location_id = ?")) {
			ps.setInt(1, locationId);
			ps.setInt(2, locationId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getInt(1) : 0;
			}
		}
	}

	@Override
	public int countOpenForDriver(int driverId) throws SQLException {
		return count("SELECT COUNT(*) FROM job WHERE driver_id = ? AND status <> 'DELIVERED'", driverId);
	}

	@Override
	public List<DriverScore> onTimeRanking() throws SQLException {
		String sql = "SELECT d.id, d.name,"
				+ " SUM(CASE WHEN e.time <= j.dropoff_by THEN 1 ELSE 0 END) AS on_time,"
				+ " COUNT(*) AS total"
				+ " FROM job j"
				+ " JOIN driver d ON d.id = j.driver_id"
				+ " JOIN custody_event e ON e.job_id = j.id AND e.type = 'DELIVERED'"
				+ " GROUP BY d.id, d.name"
				+ " ORDER BY on_time DESC, total DESC, d.name";
		List<DriverScore> result = new ArrayList<>();
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				result.add(new DriverScore(rs.getInt("id"), rs.getString("name"), rs.getInt("on_time"),
						rs.getInt("total")));
			}
		}
		return result;
	}

	/**
	 * Runs a COUNT query with one integer parameter.
	 *
	 * @param sql   the query
	 * @param value the parameter
	 * @return the count
	 * @throws SQLException if the query fails
	 */
	private int count(String sql, int value) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(sql)) {
			ps.setInt(1, value);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getInt(1) : 0;
			}
		}
	}

	/**
	 * Loads one job on an existing connection, so it can run inside a
	 * transaction.
	 *
	 * @param c  an open connection
	 * @param id the job
	 * @return the job, or null
	 * @throws SQLException if the query fails
	 */
	private Job findById(Connection c, int id) throws SQLException {
		try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM job WHERE id = ?")) {
			ps.setInt(1, id);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? read(rs) : null;
			}
		}
	}

	/**
	 * Fills placeholders 1 to 8 with a job's editable fields.
	 *
	 * @param ps  the statement
	 * @param job the job
	 * @throws SQLException if a value cannot be set
	 */
	private void setEditableFields(PreparedStatement ps, Job job) throws SQLException {
		ps.setInt(1, job.getClientId());
		ps.setInt(2, job.getPickupLocationId());
		ps.setInt(3, job.getDropoffLocationId());
		ps.setString(4, DbTime.format(job.getPickupBy()));
		ps.setString(5, DbTime.format(job.getDropoffBy()));
		ps.setDouble(6, job.getTempMin());
		ps.setDouble(7, job.getTempMax());
		ps.setString(8, DbTime.format(job.getTdgExpiry()));
	}

	/**
	 * Builds a job from the current row.
	 *
	 * @param rs a result set positioned on a row
	 * @return the job
	 * @throws SQLException if a column cannot be read
	 */
	private Job read(ResultSet rs) throws SQLException {
		Job j = new Job();
		j.setId(rs.getInt("id"));
		j.setClientId(rs.getInt("client_id"));
		j.setPickupLocationId(rs.getInt("pickup_location_id"));
		j.setDropoffLocationId(rs.getInt("dropoff_location_id"));
		j.setPickupBy(DbTime.parseDateTime(rs.getString("pickup_by")));
		j.setDropoffBy(DbTime.parseDateTime(rs.getString("dropoff_by")));
		j.setTempMin(rs.getDouble("temp_min"));
		j.setTempMax(rs.getDouble("temp_max"));
		j.setTdgExpiry(DbTime.parseDate(rs.getString("tdg_expiry")));
		j.setStatus(JobStatus.valueOf(rs.getString("status")));
		int driver = rs.getInt("driver_id");
		j.setDriverId(rs.wasNull() ? null : driver);
		return j;
	}

	/**
	 * Returns the current time, without fractions of a second.
	 *
	 * @return the current time, without fractions of a second
	 */
	static LocalDateTime now() {
		return LocalDateTime.now().withNano(0);
	}
}
