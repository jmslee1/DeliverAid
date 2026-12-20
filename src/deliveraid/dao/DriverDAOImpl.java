/*
 * File: DriverDAOImpl.java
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

import deliveraid.model.Driver;

/**
 * SQLite implementation of {@link DriverDAO}. The active flag is stored as
 * INTEGER 0 or 1, because SQLite has no boolean type.
 *
 * @author James Lee
 */
public class DriverDAOImpl implements DriverDAO {

	/**
	 * Creates a DAO that uses the shared {@link DBConnection}.
	 */
	public DriverDAOImpl() {
	}

	@Override
	public List<Driver> findAll() throws SQLException {
		List<Driver> result = new ArrayList<>();
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement("SELECT id, name, pin, active FROM driver ORDER BY name");
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				result.add(read(rs));
			}
		}
		return result;
	}

	@Override
	public Driver findById(int id) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement("SELECT id, name, pin, active FROM driver WHERE id = ?")) {
			ps.setInt(1, id);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? read(rs) : null;
			}
		}
	}

	@Override
	public Driver insert(Driver d) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement("INSERT INTO driver (name, pin, active) VALUES (?, ?, ?)",
						Statement.RETURN_GENERATED_KEYS)) {
			ps.setString(1, d.getName());
			ps.setString(2, d.getPin());
			ps.setInt(3, d.isActive() ? 1 : 0);
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				if (keys.next()) {
					d.setId(keys.getInt(1));
				}
			}
		}
		return d;
	}

	@Override
	public void update(Driver d) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement("UPDATE driver SET name = ?, pin = ?, active = ? WHERE id = ?")) {
			ps.setString(1, d.getName());
			ps.setString(2, d.getPin());
			ps.setInt(3, d.isActive() ? 1 : 0);
			ps.setInt(4, d.getId());
			ps.executeUpdate();
		}
	}

	@Override
	public void delete(int id) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement("DELETE FROM driver WHERE id = ?")) {
			ps.setInt(1, id);
			ps.executeUpdate();
		}
	}

	/**
	 * Builds a driver from the current row.
	 *
	 * @param rs a result set positioned on a row
	 * @return the driver
	 * @throws SQLException if a column cannot be read
	 */
	private Driver read(ResultSet rs) throws SQLException {
		Driver d = new Driver();
		d.setId(rs.getInt("id"));
		d.setName(rs.getString("name"));
		d.setPin(rs.getString("pin"));
		d.setActive(rs.getInt("active") == 1);
		return d;
	}
}
