package domain;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Opens JDBC connections for every SqlDao and DbSchema.<br>
 * The URL can be overridden with -Dhrs.db.url=... (for example to use a test server).
 */
public class Db {

	public static final String DEFAULT_URL = "jdbc:hsqldb:hsql://localhost;shutdown=true";

	private static final String DRIVER_NAME = "org.hsqldb.jdbcDriver";

	private static final String ID = "sa";

	private static final String PASSWORD = "";

	private Db() {
	}

	public static String getUrl() {
		return System.getProperty("hrs.db.url", DEFAULT_URL);
	}

	public static Connection getConnection() throws SQLException {
		try {
			Class.forName(DRIVER_NAME);
		}
		catch (ClassNotFoundException e) {
			throw new SQLException("JDBC driver not found: " + DRIVER_NAME, e);
		}
		return DriverManager.getConnection(getUrl(), ID, PASSWORD);
	}
}
