package deliveraid.demo;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DbSmokeTest {
    public static void main(String[] args) {
        String url = "jdbc:sqlite:deliveraid.db";
        try (Connection conn = DriverManager.getConnection(url);
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS smoke (id INTEGER PRIMARY KEY)");
            System.out.println("Connected: " + conn.getMetaData().getDatabaseProductVersion());
        } catch (SQLException e) {
            System.out.println("DB error: " + e.getMessage());
        }
    }
}