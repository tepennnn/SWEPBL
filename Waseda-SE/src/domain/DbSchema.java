package domain;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import domain.user.UserManager;

/**
 * Brings an existing mydb up to the schema the GUI needs, so the database does not have to be
 * recreated: adds CUSTOMER / STAFF tables and RESERVATION.CUSTOMERID if they are missing, and
 * seeds one demo account of each kind while a table has no accounts.
 */
public class DbSchema {

	private static final String URL = "jdbc:hsqldb:hsql://localhost;shutdown=true";

	public static final String DEMO_CUSTOMER = "guest";

	public static final String DEMO_CUSTOMER_PASSWORD = "guest123";

	public static final String DEMO_STAFF = "staff";

	public static final String DEMO_STAFF_PASSWORD = "staff123";

	public static void ensure() throws SQLException, ClassNotFoundException {
		Class.forName("org.hsqldb.jdbcDriver");
		Connection connection = DriverManager.getConnection(URL, "sa", "");
		try {
			if (!tableExists(connection, "CUSTOMER")) {
				createUserTable(connection, "CUSTOMER");
			}
			if (!tableExists(connection, "STAFF")) {
				createUserTable(connection, "STAFF");
			}
			if (isEmpty(connection, "CUSTOMER")) {
				seed(connection, "CUSTOMER", DEMO_CUSTOMER, DEMO_CUSTOMER_PASSWORD, "Guest Customer");
			}
			if (isEmpty(connection, "STAFF")) {
				seed(connection, "STAFF", DEMO_STAFF, DEMO_STAFF_PASSWORD, "Front Desk");
			}
			if (!columnExists(connection, "RESERVATION", "CUSTOMERID")) {
				execute(connection, "ALTER TABLE RESERVATION ADD COLUMN CUSTOMERID VARCHAR(50)");
			}
		}
		finally {
			connection.close();
		}
	}

	private static void createUserTable(Connection connection, String table) throws SQLException {
		execute(connection, "CREATE TABLE " + table
				+ "(USERNAME VARCHAR(50) NOT NULL PRIMARY KEY, PASSWORD VARCHAR(200) NOT NULL, NAME VARCHAR(100))");
	}

	private static void seed(Connection connection, String table, String username, String password,
			String name) throws SQLException {
		PreparedStatement statement = connection.prepareStatement("INSERT INTO " + table
				+ " (USERNAME, PASSWORD, NAME) VALUES (?, ?, ?)");
		try {
			statement.setString(1, username);
			statement.setString(2, UserManager.hashPassword(password));
			statement.setString(3, name);
			statement.executeUpdate();
		}
		finally {
			statement.close();
		}
	}

	private static boolean tableExists(Connection connection, String table) throws SQLException {
		DatabaseMetaData meta = connection.getMetaData();
		ResultSet resultSet = meta.getTables(null, null, table, null);
		try {
			return resultSet.next();
		}
		finally {
			resultSet.close();
		}
	}

	private static boolean isEmpty(Connection connection, String table) throws SQLException {
		Statement statement = connection.createStatement();
		try {
			ResultSet resultSet = statement.executeQuery("SELECT COUNT(*) FROM " + table);
			resultSet.next();
			return resultSet.getInt(1) == 0;
		}
		finally {
			statement.close();
		}
	}

	private static boolean columnExists(Connection connection, String table, String column)
			throws SQLException {
		DatabaseMetaData meta = connection.getMetaData();
		ResultSet resultSet = meta.getColumns(null, null, table, column);
		try {
			return resultSet.next();
		}
		finally {
			resultSet.close();
		}
	}

	private static void execute(Connection connection, String sql) throws SQLException {
		Statement statement = connection.createStatement();
		try {
			statement.execute(sql);
		}
		finally {
			statement.close();
		}
	}
}
