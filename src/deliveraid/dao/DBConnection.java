/*
 * File: DBConnection.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * The single point of access to the SQLite database (Singleton). The first call
 * to {@link #getInstance()} creates any missing tables; after that, each DAO
 * call borrows a fresh connection with {@link #getConnection()} and closes it
 * when done.
 *
 * @author James Lee
 */
public final class DBConnection {

	/** Name of the database file, kept in the {@link DataFolder}. */
	public static final String DB_FILE = "deliveraid.db";

	/** In-memory database shared by every connection; used by tests. */
	public static final String MEMORY_URL = "jdbc:sqlite:file:deliveraid_test?mode=memory&cache=shared";

	/** The one instance. */
	private static DBConnection instance;

	/** JDBC URL of the database in use. */
	private final String url;

	/**
	 * Held open for an in-memory database, which would otherwise vanish as soon
	 * as its last connection closed. Null for a file database.
	 */
	private final Connection keepAlive;

	/**
	 * Private: other classes call {@link #getInstance()}.
	 *
	 * @param url JDBC URL of the database
	 * @throws SQLException if the database cannot be opened or set up
	 */
	private DBConnection(String url) throws SQLException {
		this.url = url;
		this.keepAlive = url.contains("mode=memory") ? DriverManager.getConnection(url) : null;
		createTables();
	}

	/**
	 * Returns the address of the app's database file in the data folder.
	 *
	 * @return the JDBC URL
	 */
	public static String defaultUrl() {
		return "jdbc:sqlite:" + DataFolder.file(DB_FILE);
	}

	/**
	 * Returns the one instance, opening the app's database on first use.
	 *
	 * @return the instance
	 * @throws SQLException if the database cannot be opened or set up
	 */
	public static synchronized DBConnection getInstance() throws SQLException {
		if (instance == null) {
			instance = new DBConnection(defaultUrl());
		}
		return instance;
	}

	/**
	 * Switches to another database, e.g. {@link #MEMORY_URL} for tests. Call
	 * before any DAO is used.
	 *
	 * @param newUrl JDBC URL of the database
	 * @throws SQLException if the database cannot be opened or set up
	 */
	public static synchronized void useDatabase(String newUrl) throws SQLException {
		if (instance != null && instance.keepAlive != null) {
			instance.keepAlive.close();
		}
		instance = new DBConnection(newUrl);
	}

	/**
	 * Opens a connection with foreign keys enforced. The caller closes it,
	 * normally with try-with-resources.
	 * <p>
	 * Several threads may write at once (the console, the telemetry writer and
	 * each connected driver), each on its own connection. SQLite lets only one
	 * write at a time, so a connection that finds the database busy waits up to
	 * five seconds for its turn instead of failing at once.
	 *
	 * @return an open connection
	 * @throws SQLException if the connection fails
	 */
	public Connection getConnection() throws SQLException {
		Connection connection = DriverManager.getConnection(url);
		try (Statement s = connection.createStatement()) {
			s.execute("PRAGMA foreign_keys = ON");
			s.execute("PRAGMA busy_timeout = 5000");
		}
		return connection;
	}

	/**
	 * Creates the six tables if they do not exist yet. Jobs are numbered from
	 * 101.
	 *
	 * @throws SQLException if a statement fails
	 */
	private void createTables() throws SQLException {
		String[] ddl = {
				"CREATE TABLE IF NOT EXISTS client ("
						+ " id INTEGER PRIMARY KEY AUTOINCREMENT,"
						+ " name TEXT NOT NULL,"
						+ " type TEXT NOT NULL,"
						+ " phone TEXT)",
				"CREATE TABLE IF NOT EXISTS location ("
						+ " id INTEGER PRIMARY KEY AUTOINCREMENT,"
						+ " client_id INTEGER NOT NULL REFERENCES client(id),"
						+ " label TEXT NOT NULL,"
						+ " address TEXT NOT NULL,"
						+ " postal_code TEXT,"
						+ " lat REAL NOT NULL,"
						+ " lon REAL NOT NULL)",
				"CREATE TABLE IF NOT EXISTS driver ("
						+ " id INTEGER PRIMARY KEY AUTOINCREMENT,"
						+ " name TEXT NOT NULL,"
						+ " pin TEXT NOT NULL,"
						+ " active INTEGER NOT NULL DEFAULT 1)",
				"CREATE TABLE IF NOT EXISTS job ("
						+ " id INTEGER PRIMARY KEY AUTOINCREMENT,"
						+ " client_id INTEGER NOT NULL REFERENCES client(id),"
						+ " pickup_location_id INTEGER NOT NULL REFERENCES location(id),"
						+ " dropoff_location_id INTEGER NOT NULL REFERENCES location(id),"
						+ " pickup_by TEXT NOT NULL,"
						+ " dropoff_by TEXT NOT NULL,"
						+ " temp_min REAL NOT NULL,"
						+ " temp_max REAL NOT NULL,"
						+ " tdg_expiry TEXT,"
						+ " status TEXT NOT NULL,"
						+ " driver_id INTEGER REFERENCES driver(id))",
				"CREATE TABLE IF NOT EXISTS custody_event ("
						+ " id INTEGER PRIMARY KEY AUTOINCREMENT,"
						+ " job_id INTEGER NOT NULL REFERENCES job(id) ON DELETE CASCADE,"
						+ " type TEXT NOT NULL,"
						+ " time TEXT NOT NULL,"
						+ " actor TEXT NOT NULL,"
						+ " note TEXT)",
				"CREATE TABLE IF NOT EXISTS temp_reading ("
						+ " id INTEGER PRIMARY KEY AUTOINCREMENT,"
						+ " job_id INTEGER NOT NULL REFERENCES job(id) ON DELETE CASCADE,"
						+ " driver_id INTEGER NOT NULL REFERENCES driver(id),"
						+ " celsius REAL NOT NULL,"
						+ " time TEXT NOT NULL)" };

		try (Connection c = getConnection(); Statement s = c.createStatement()) {
			for (String sql : ddl) {
				s.execute(sql);
			}
			try (ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM sqlite_sequence WHERE name = 'job'")) {
				if (rs.next() && rs.getInt(1) == 0) {
					s.execute("INSERT INTO sqlite_sequence (name, seq) VALUES ('job', 100)");
				}
			}
		}
	}
}
