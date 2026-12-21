package domain;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import domain.payment.PaymentMethod;
import domain.room.RoomType;
import domain.user.UserManager;

/**
 * Checks the database on start-up and fills in what the app needs: CUSTOMER / STAFF tables if
 * missing, one demo account of each kind while a table has no accounts, and the rooms of every
 * RoomType while ROOM is empty. A database with the old single-night tables is refused.
 */
public class DbSchema {

	public static final String DEMO_CUSTOMER = "guest";

	public static final String DEMO_CUSTOMER_PASSWORD = "guest123";

	public static final String DEMO_STAFF = "staff";

	public static final String DEMO_STAFF_PASSWORD = "staff123";

	/**
	 * One column per table that only the current schema has
	 */
	private static final String[][] REQUIRED_COLUMNS = { { "ROOM", "CAPACITY" },
			{ "RESERVATION", "CHECKINDATE" }, { "PAYMENT", "RESERVATIONNUMBER" } };

	/**
	 * The database was created for an older version of the app (or not set up at all)
	 */
	public static class OutdatedSchemaException extends Exception {

		OutdatedSchemaException(String table, String column) {
			super("The database tables are from an older version of the app\n(" + table + "."
					+ column + " is missing).\n\n"
					+ "To recreate them, with the database server running:\n"
					+ "  1. Start dev_program_DB/mydb/runManager.bat\n"
					+ "  2. File > Open Script... and choose dev_program_DB/mydb/setup.sql\n"
					+ "  3. Press Execute, then start the app again.\n\n"
					+ "This deletes all reservations and accounts.\n"
					+ "The demo accounts (guest, staff) are created again on start.");
		}
	}

	public static void ensure() throws SQLException, OutdatedSchemaException {
		Connection connection = Db.getConnection();
		try {
			for (int i = 0; i < REQUIRED_COLUMNS.length; i++) {
				String table = REQUIRED_COLUMNS[i][0];
				String column = REQUIRED_COLUMNS[i][1];
				if (!columnExists(connection, table, column)) {
					throw new OutdatedSchemaException(table, column);
				}
			}
			if (!tableExists(connection, "CUSTOMER")) {
				createUserTable(connection, "CUSTOMER");
			}
			if (!tableExists(connection, "STAFF")) {
				createUserTable(connection, "STAFF");
			}
			// Databases from before payment methods: keep the bills and add the column
			if (!columnExists(connection, "PAYMENT", "METHOD")) {
				execute(connection, "ALTER TABLE PAYMENT ADD COLUMN METHOD VARCHAR(20) DEFAULT '"
						+ PaymentMethod.DEFAULT.getCode() + "' NOT NULL");
			}
			if (isEmpty(connection, "CUSTOMER")) {
				seed(connection, "CUSTOMER", DEMO_CUSTOMER, DEMO_CUSTOMER_PASSWORD, "Guest Customer");
			}
			if (isEmpty(connection, "STAFF")) {
				seed(connection, "STAFF", DEMO_STAFF, DEMO_STAFF_PASSWORD, "Front Desk");
			}
			if (isEmpty(connection, "ROOM")) {
				insertRooms(connection);
			}
		}
		finally {
			connection.close();
		}
	}

	/**
	 * Inserts all rooms in one transaction, so ROOM is either complete or still empty
	 */
	private static void insertRooms(Connection connection) throws SQLException {
		PreparedStatement statement = connection.prepareStatement(
				"INSERT INTO ROOM (ROOMNUMBER, CAPACITY, PRICE) VALUES (?, ?, ?)");
		connection.setAutoCommit(false);
		try {
			for (RoomType type : RoomType.values()) {
				for (int number = type.getFirstRoomNumber(); number <= type.getLastRoomNumber(); number++) {
					statement.setString(1, String.valueOf(number));
					statement.setInt(2, type.getCapacity());
					statement.setInt(3, type.getPricePerNight());
					statement.addBatch();
				}
			}
			statement.executeBatch();
			connection.commit();
		}
		catch (SQLException e) {
			connection.rollback();
			throw e;
		}
		finally {
			connection.setAutoCommit(true);
			statement.close();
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
