package hrs;

import app.web.WebServer;

/**
 * The web server on a test database; the tests in frontend/tests start it
 */
public class TestServer {

	public static void main(String[] args) throws Exception {
		TestDatabase.reset();
		WebServer.main(args);
	}
}
