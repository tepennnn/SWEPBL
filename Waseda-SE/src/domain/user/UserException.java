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

	private static final String MESSAGE_LOGIN_FAILED = "Incorrect username or password";

	private static final String MESSAGE_USERNAME_TAKEN = "Username is already taken";

	private static final String MESSAGE_DB_EXEC_QUERY_ERROR = "DB execution query error";

	private static final String MESSAGE_DB_CONNECT_ERROR = "DB connection error";

	private static final String MESSAGE_DB_CLOSE_ERROR = "DB close error";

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
			default:
				return "";
		}
	}

	public List getDetailMessages() {
		return detailMessages;
	}
}
