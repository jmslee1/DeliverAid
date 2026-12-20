/*
 * File: ClientDAOImpl.java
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

import deliveraid.model.Client;

/**
 * SQLite implementation of {@link ClientDAO}.
 *
 * @author James Lee
 */
public class ClientDAOImpl implements ClientDAO {

	/**
	 * Creates a DAO that uses the shared {@link DBConnection}.
	 */
	public ClientDAOImpl() {
	}

	@Override
	public List<Client> findAll() throws SQLException {
		String sql = "SELECT id, name, type, phone FROM client ORDER BY name";
		List<Client> result = new ArrayList<>();
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				Client client = new Client();
				client.setId(rs.getInt("id"));
				client.setName(rs.getString("name"));
				client.setType(rs.getString("type"));
				client.setPhone(rs.getString("phone"));
				result.add(client);
			}
		}
		return result;
	}

	@Override
	public Client insert(Client client) throws SQLException {
		String sql = "INSERT INTO client (name, type, phone) VALUES (?, ?, ?)";
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
			ps.setString(1, client.getName());
			ps.setString(2, client.getType());
			ps.setString(3, client.getPhone());
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				if (keys.next()) {
					client.setId(keys.getInt(1));
				}
			}
		}
		return client;
	}

	@Override
	public void update(Client client) throws SQLException {
		String sql = "UPDATE client SET name = ?, type = ?, phone = ? WHERE id = ?";
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement(sql)) {
			ps.setString(1, client.getName());
			ps.setString(2, client.getType());
			ps.setString(3, client.getPhone());
			ps.setInt(4, client.getId());
			ps.executeUpdate();
		}
	}

	@Override
	public void delete(int id) throws SQLException {
		try (Connection c = DBConnection.getInstance().getConnection();
				PreparedStatement ps = c.prepareStatement("DELETE FROM client WHERE id = ?")) {
			ps.setInt(1, id);
			ps.executeUpdate();
		}
	}
}
