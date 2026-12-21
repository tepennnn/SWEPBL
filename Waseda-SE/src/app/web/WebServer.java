package app.web;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import app.AppException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import domain.Db;
import domain.DbSchema;
import domain.user.User;

/**
 * Web entry point for Hotel Reservation System: serves the pages in webroot and the API under
 * /api on http://localhost:8080 (this computer only).<br>
 * Options: -Dhrs.web.port, -Dhrs.web.root, -Dhrs.db.url.
 */
public class WebServer {

	private static final String SESSION_COOKIE = "hrs_session";

	/** Other websites cannot send this header, so they cannot act for a logged-in user */
	private static final String REQUEST_HEADER = "X-HRS-Request";

	private static final int MAX_BODY_BYTES = 64 * 1024;

	private static final SecureRandom RANDOM = new SecureRandom();

	private final Api api = new Api();

	private final Map<String, User> sessions = new HashMap<String, User>();

	private final Path webRoot;

	private WebServer(Path webRoot) {
		this.webRoot = webRoot;
	}

	private void handle(HttpExchange exchange) throws IOException {
		try {
			exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
			exchange.getResponseHeaders().set("X-Frame-Options", "DENY");
			String path = exchange.getRequestURI().getPath();
			if (path.startsWith("/api/")) {
				handleApi(exchange, path);
			}
			else {
				sendFile(exchange, path);
			}
		}
		catch (RuntimeException e) {
			e.printStackTrace();
			sendError(exchange, 500, "Something went wrong on the server");
		}
		finally {
			exchange.close();
		}
	}

	// --------------------------------------------------------------------- API

	private void handleApi(HttpExchange exchange, String path) throws IOException {
		String method = exchange.getRequestMethod();
		try {
			boolean post = method.equals("POST");
			if (post && exchange.getRequestHeaders().getFirst(REQUEST_HEADER) == null) {
				throw new ApiException(403, "Request refused");
			}
			Map<String, String> params = parseForm(post ? readBody(exchange) : exchange
					.getRequestURI().getRawQuery());
			String token = sessionToken(exchange);
			User before = sessions.get(token);
			Api.Session session = new Api.Session(before);
			Object result = api.handle(method, path, params, session);
			if (session.user != before) {
				replaceSession(exchange, token, session.user);
			}
			sendJson(exchange, 200, result);
		}
		catch (ApiException e) {
			sendError(exchange, e.getStatus(), e.getMessage());
		}
		catch (AppException e) {
			if (e.getCause() != null && e.getCause().getCause() instanceof SQLException) {
				e.printStackTrace();
				sendError(exchange, 500, "The database is not responding. Check that its server is running");
			}
			else {
				sendError(exchange, 400, String.valueOf(e.getDetailMessages().get(0)));
			}
		}
	}

	/**
	 * Drops the old session and, after a login, starts one under a new random token
	 */
	private void replaceSession(HttpExchange exchange, String oldToken, User user) {
		sessions.remove(oldToken);
		String token = "";
		if (user != null) {
			byte[] bytes = new byte[32];
			RANDOM.nextBytes(bytes);
			token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
			sessions.put(token, user);
		}
		exchange.getResponseHeaders().set("Set-Cookie", SESSION_COOKIE + "=" + token
				+ "; Path=/; HttpOnly; SameSite=Strict" + (user == null ? "; Max-Age=0" : ""));
	}

	private static String sessionToken(HttpExchange exchange) {
		String header = exchange.getRequestHeaders().getFirst("Cookie");
		if (header != null) {
			for (String cookie : header.split(";")) {
				if (cookie.trim().startsWith(SESSION_COOKIE + "=")) {
					return cookie.trim().substring(SESSION_COOKIE.length() + 1);
				}
			}
		}
		return null;
	}

	private static String readBody(HttpExchange exchange) throws IOException, ApiException {
		InputStream in = exchange.getRequestBody();
		byte[] body = in.readNBytes(MAX_BODY_BYTES + 1);
		if (body.length > MAX_BODY_BYTES) {
			throw new ApiException(413, "Request is too large");
		}
		return new String(body, StandardCharsets.UTF_8);
	}

	private static Map<String, String> parseForm(String form) throws ApiException {
		Map<String, String> params = new HashMap<String, String>();
		if (form == null || form.length() == 0) {
			return params;
		}
		try {
			for (String pair : form.split("&")) {
				int separator = pair.indexOf('=');
				if (separator > 0) {
					params.put(URLDecoder.decode(pair.substring(0, separator),
							StandardCharsets.UTF_8), URLDecoder.decode(pair.substring(separator + 1),
							StandardCharsets.UTF_8));
				}
			}
		}
		catch (IllegalArgumentException e) {
			throw new ApiException(400, "Request could not be read");
		}
		return params;
	}

	private static void sendError(HttpExchange exchange, int status, String message)
			throws IOException {
		sendJson(exchange, status, Json.object("error", message));
	}

	private static void sendJson(HttpExchange exchange, int status, Object value)
			throws IOException {
		exchange.getResponseHeaders().set("Cache-Control", "no-store");
		send(exchange, status, "application/json", Json.write(value).getBytes(
				StandardCharsets.UTF_8));
	}

	// ------------------------------------------------------------------- pages

	private void sendFile(HttpExchange exchange, String path) throws IOException {
		Path file = webRoot.resolve(path.equals("/") ? "index.html" : path.substring(1))
				.normalize();
		if (!exchange.getRequestMethod().equals("GET") || !file.startsWith(webRoot)
				|| !Files.isRegularFile(file)) {
			send(exchange, 404, "text/plain", "Not found".getBytes(StandardCharsets.UTF_8));
			return;
		}
		exchange.getResponseHeaders().set("Cache-Control", "no-cache");
		send(exchange, 200, contentType(file.toString()), Files.readAllBytes(file));
	}

	private static String contentType(String file) {
		if (file.endsWith(".html")) {
			return "text/html; charset=utf-8";
		}
		if (file.endsWith(".js")) {
			return "text/javascript; charset=utf-8";
		}
		if (file.endsWith(".css")) {
			return "text/css; charset=utf-8";
		}
		if (file.endsWith(".svg")) {
			return "image/svg+xml";
		}
		if (file.endsWith(".woff2")) {
			return "font/woff2";
		}
		return "application/octet-stream";
	}

	private static void send(HttpExchange exchange, int status, String contentType, byte[] body)
			throws IOException {
		exchange.getResponseHeaders().set("Content-Type", contentType);
		exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
		exchange.getResponseBody().write(body);
	}

	// ----------------------------------------------------------------- startup

	public static void main(String[] args) throws IOException {
		int port = Integer.getInteger("hrs.web.port", 8080);
		Path webRoot = Paths.get(System.getProperty("hrs.web.root", "webroot")).toAbsolutePath()
				.normalize();
		if (!Files.isRegularFile(webRoot.resolve("index.html"))) {
			fail("No pages found in " + webRoot + ".\nRun this from the Waseda-SE folder.");
		}
		try {
			DbSchema.ensure();
		}
		catch (DbSchema.OutdatedSchemaException e) {
			fail(e.getMessage());
		}
		catch (SQLException e) {
			fail("Could not connect to the database (" + Db.getUrl()
					+ ").\nStart the HSQLDB server (dev_program_DB/mydb/runServer.bat) first.\n\n"
					+ e.getMessage());
		}

		HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress
				.getLoopbackAddress(), port), 0);
		WebServer webServer = new WebServer(webRoot);
		server.createContext("/", webServer::handle);
		// No executor on purpose: requests then run one at a time. Finding a free room and booking
		// it are separate steps, and DateUtil's formatter must not be shared between threads.
		server.start();
		System.out.println("Hotel Reservation System is running on http://localhost:" + port);
	}

	private static void fail(String message) {
		System.err.println(message);
		System.exit(1);
	}
}
