package domain.user;

import java.util.ArrayList;
import java.util.List;

/**
 * Exception specific to user accounts
 */
public class UserException extends Exception {

	private List detailMessages = new ArrayList();

	public static final int CODE_LOGIN_FAILED = 1;

	public static final int CODE_USERNAME_TAKEN = 2;

	public static final int CODE_DB_EXEC_QUERY_ERROR = 3;

	public static final int CODE_DB_CONNECT_ERROR = 4;

	public static final int CODE_DB_CLOSE_ERROR = 5;

	public static final int CODE_INVALID_USERNAME = 6;

	public static final int CODE_INVALID_NAME = 7;

	public static final int CODE_INVALID_PASSWORD = 8;

	private static final String MESSAGE_LOGIN_FAILED = "Incorrect username or password";

	private static final String MESSAGE_USERNAME_TAKEN = "Username is already taken";

	private static final String MESSAGE_DB_EXEC_QUERY_ERROR = "DB execution query error";

	private static final String MESSAGE_DB_CONNECT_ERROR = "DB connection error";

	private static final String MESSAGE_DB_CLOSE_ERROR = "DB close error";

	private static final String MESSAGE_INVALID_USERNAME = "Enter a username of up to "
			+ UserManager.MAX_USERNAME_LENGTH + " characters";

	private static final String MESSAGE_INVALID_NAME = "Enter a name of up to "
			+ UserManager.MAX_NAME_LENGTH + " characters";

	private static final String MESSAGE_INVALID_PASSWORD = "Use a password of at least "
			+ UserManager.MIN_PASSWORD_LENGTH + " characters";

	private int code;

	public UserException(int code) {
		super();
		this.code = code;
	}

	public UserException(int code, Throwable cause) {
		super(cause);
		this.code = code;
	}

	public int getCode() {
		return code;
	}

	public String getMessage() {
		switch (code) {
			case CODE_LOGIN_FAILED:
				return MESSAGE_LOGIN_FAILED;
			case CODE_USERNAME_TAKEN:
				return MESSAGE_USERNAME_TAKEN;
			case CODE_DB_EXEC_QUERY_ERROR:
				return MESSAGE_DB_EXEC_QUERY_ERROR;
			case CODE_DB_CONNECT_ERROR:
				return MESSAGE_DB_CONNECT_ERROR;
			case CODE_DB_CLOSE_ERROR:
				return MESSAGE_DB_CLOSE_ERROR;
			case CODE_INVALID_USERNAME:
				return MESSAGE_INVALID_USERNAME;
			case CODE_INVALID_NAME:
				return MESSAGE_INVALID_NAME;
			case CODE_INVALID_PASSWORD:
				return MESSAGE_INVALID_PASSWORD;
			default:
				return "";
		}
	}

	public List getDetailMessages() {
		return detailMessages;
	}
}
