/*
 * File: LocationDAOImpl.java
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

import deliveraid.model.Location;

/**
 * SQLite implementation of {@link LocationDAO}.
 *
 * @author James Lee
 */
public class LocationDAOImpl implements LocationDAO {

	/**
	 * Creates a DAO that uses the shared {@link DBConnection}.
	 */
	public LocationDAOImpl() {
	}

	@Override
	public List<Location> findAll() throws SQLException {
		String sql = "SELECT id, client_id, label, address, postal_code, lat, lon FROM location ORDER BY label";
		List<Location> result = new ArrayList<>();
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				Location l = new Location();
				l.setId(rs.getInt("id"));
				l.setClientId(rs.getInt("client_id"));
				l.setLabel(rs.getString("label"));
				l.setAddress(rs.getString("address"));
				l.setPostalCode(rs.getString("postal_code"));
				l.setLat(rs.getDouble("lat"));
				l.setLon(rs.getDouble("lon"));
				result.add(l);
			}
		}
		return result;
	}

	@Override
	public Location insert(Location l) throws SQLException {
		String sql = "INSERT INTO location (client_id, label, address, postal_code, lat, lon) VALUES (?, ?, ?, ?, ?, ?)";
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
			setFields(ps, l);
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				if (keys.next()) {
					l.setId(keys.getInt(1));
				}
			}
		}
		return l;
	}

	@Override
	public void update(Location l) throws SQLException {
		String sql = "UPDATE location SET client_id = ?, label = ?, address = ?, postal_code = ?, lat = ?, lon = ?"
				+ " WHERE id = ?";
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(sql)) {
			setFields(ps, l);
			ps.setInt(7, l.getId());
			ps.executeUpdate();
		}
	}

	@Override
	public void delete(int id) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement("DELETE FROM location WHERE id = ?")) {
			ps.setInt(1, id);
			ps.executeUpdate();
		}
	}

	@Override
	public int countForClient(int clientId) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM location WHERE client_id = ?")) {
			ps.setInt(1, clientId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getInt(1) : 0;
			}
		}
	}

	/**
	 * Fills placeholders 1 to 6 with a location's fields.
	 *
	 * @param ps the statement
	 * @param l  the location
	 * @throws SQLException if a value cannot be set
	 */
	private void setFields(PreparedStatement ps, Location l) throws SQLException {
		ps.setInt(1, l.getClientId());
		ps.setString(2, l.getLabel());
		ps.setString(3, l.getAddress());
		ps.setString(4, l.getPostalCode());
		ps.setDouble(5, l.getLat());
		ps.setDouble(6, l.getLon());
	}
}
