package domain.user;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * DB SQL implementation of User Data Object interface<br>
 * Uses PreparedStatement because username/password come straight from the login form.
 */
public class UserSqlDao implements UserDao {

	private static final String ID = "sa";

	private static final String PASSWORD = "";

	private static final String DRIVER_NAME = "org.hsqldb.jdbcDriver";

	private static final String URL = "jdbc:hsqldb:hsql://localhost;shutdown=true";

	public static final String CUSTOMER_TABLE = "CUSTOMER";

	public static final String STAFF_TABLE = "STAFF";

	private static String tableFor(String role) {
		return User.ROLE_STAFF.equals(role) ? STAFF_TABLE : CUSTOMER_TABLE;
	}

	public User getUser(String role, String username) throws UserException {
		Connection connection = null;
		PreparedStatement statement = null;
		ResultSet resultSet = null;
		try {
			connection = getConnection();
			statement = connection.prepareStatement("SELECT USERNAME, PASSWORD, NAME FROM "
					+ tableFor(role) + " WHERE USERNAME = ?");
			statement.setString(1, username);
			resultSet = statement.executeQuery();
			if (!resultSet.next()) {
				return null;
			}
			User user = new User();
			user.setUsername(resultSet.getString("USERNAME"));
			user.setPasswordHash(resultSet.getString("PASSWORD"));
			user.setName(resultSet.getString("NAME"));
			user.setRole(role);
			return user;
		}
		catch (SQLException e) {
			UserException exception = new UserException(UserException.CODE_DB_EXEC_QUERY_ERROR, e);
			exception.getDetailMessages().add("getUser()");
			throw exception;
		}
		finally {
			close(resultSet, statement, connection);
		}
	}

	public void createUser(User user) throws UserException {
		Connection connection = null;
		PreparedStatement statement = null;
		try {
			connection = getConnection();
			statement = connection.prepareStatement("INSERT INTO " + tableFor(user.getRole())
					+ " (USERNAME, PASSWORD, NAME) VALUES (?, ?, ?)");
			statement.setString(1, user.getUsername());
			statement.setString(2, user.getPasswordHash());
			statement.setString(3, user.getName());
			statement.executeUpdate();
		}
		catch (SQLException e) {
			UserException exception = new UserException(UserException.CODE_DB_EXEC_QUERY_ERROR, e);
			exception.getDetailMessages().add("createUser()");
			throw exception;
		}
		finally {
			close(null, statement, connection);
		}
	}

	private Connection getConnection() throws UserException {
		try {
			Class.forName(DRIVER_NAME);
			return DriverManager.getConnection(URL, ID, PASSWORD);
		}
		catch (Exception e) {
			throw new UserException(UserException.CODE_DB_CONNECT_ERROR, e);
		}
	}

	private void close(ResultSet resultSet, PreparedStatement statement, Connection connection)
			throws UserException {
		try {
			if (resultSet != null) {
				resultSet.close();
			}
			if (statement != null) {
				statement.close();
			}
			if (connection != null) {
				connection.close();
			}
		}
		catch (SQLException e) {
			throw new UserException(UserException.CODE_DB_CLOSE_ERROR, e);
		}
	}
}
