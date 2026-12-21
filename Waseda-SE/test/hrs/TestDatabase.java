package hrs;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.Statement;

import domain.Db;
import domain.DbSchema;

/**
 * A database in memory for the tests, built from the project's own setup.sql. The real mydb is
 * never opened.
 */
class TestDatabase {

	private static final String SETUP_SQL = "../dev_program_DB/mydb/setup.sql";

	private TestDatabase() {
	}

	/**
	 * Starts over with empty tables, the rooms and the demo accounts
	 */
	static void reset() throws Exception {
		System.setProperty("hrs.db.url", "jdbc:hsqldb:mem:hrstest");
		String sql = new String(Files.readAllBytes(Paths.get(SETUP_SQL)), StandardCharsets.US_ASCII);
		Connection connection = Db.getConnection();
		try {
			Statement statement = connection.createStatement();
			statement.execute(sql);
			statement.close();
		}
		finally {
			connection.close();
		}
		DbSchema.ensure();
	}
}
