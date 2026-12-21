package app.web;

/**
 * A request the API refuses, with the HTTP status and the message for the user
 */
class ApiException extends Exception {

	private final int status;

	ApiException(int status, String message) {
		super(message);
		this.status = status;
	}

	int getStatus() {
		return status;
	}
}
