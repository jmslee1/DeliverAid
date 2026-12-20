/*
 * File: DbSmokeTest.java
 * Project: DeliverAid
 * Author: James Lee
 */
package deliveraid.demo;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Checks that the SQLite driver is on the class path: opens a scratch database
 * in the working folder, creates a table and prints the SQLite version.
 *
 * @author James Lee
 */
public final class DbSmokeTest {

	private DbSmokeTest() {
	}

	/**
	 * Runs the check.
	 *
	 * @param args not used
	 */
	public static void main(String[] args) {
		String url = "jdbc:sqlite:deliveraid.db";
		try (Connection conn = DriverManager.getConnection(url); Statement stmt = conn.createStatement()) {
			stmt.execute("CREATE TABLE IF NOT EXISTS smoke (id INTEGER PRIMARY KEY)");
			System.out.println("Connected: " + conn.getMetaData().getDatabaseProductVersion());
		} catch (SQLException e) {
			System.out.println("DB error: " + e.getMessage());
		}
	}
}
