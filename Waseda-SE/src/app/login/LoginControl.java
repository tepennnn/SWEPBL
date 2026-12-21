package app.login;

import app.AppException;
import app.ManagerFactory;
import domain.user.User;
import domain.user.UserException;
import domain.user.UserManager;

/**
 * Control class for customer / staff login and customer registration
 */
public class LoginControl {

	public User login(String role, String username, String password) throws AppException {
		try {
			return getUserManager().authenticate(role, username, password);
		}
		catch (UserException e) {
			throw wrap("Failed to log in", e);
		}
	}

	public User registerCustomer(String username, String password, String name) throws AppException {
		try {
			return getUserManager().registerCustomer(username, password, name);
		}
		catch (UserException e) {
			throw wrap("Failed to register", e);
		}
	}

	private AppException wrap(String message, UserException cause) {
		AppException exception = new AppException(message, cause);
		exception.getDetailMessages().add(cause.getMessage());
		exception.getDetailMessages().addAll(cause.getDetailMessages());
		return exception;
	}

	private UserManager getUserManager() {
		return ManagerFactory.getInstance().getUserManager();
	}
}
