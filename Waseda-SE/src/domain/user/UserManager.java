package domain.user;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import domain.DaoFactory;

/**
 * Manager for user accounts (login and customer registration)<br>
 * Passwords are stored as "salt:sha256(salt+password)" in hex.
 */
public class UserManager {

	static final int MAX_USERNAME_LENGTH = 50;

	static final int MAX_NAME_LENGTH = 100;

	static final int MIN_PASSWORD_LENGTH = 4;

	private static final SecureRandom RANDOM = new SecureRandom();

	public User authenticate(String role, String username, String password) throws UserException {
		if (username == null || password == null) {
			throw new UserException(UserException.CODE_LOGIN_FAILED);
		}
		User user = getUserDao().getUser(role, username);
		if (user == null || !matches(password, user.getPasswordHash())) {
			throw new UserException(UserException.CODE_LOGIN_FAILED);
		}
		return user;
	}

	public User registerCustomer(String username, String password, String name) throws UserException {
		validateAccount(username, password, name);
		UserDao userDao = getUserDao();
		if (userDao.getUser(User.ROLE_CUSTOMER, username) != null) {
			UserException exception = new UserException(UserException.CODE_USERNAME_TAKEN);
			exception.getDetailMessages().add("username[" + username + "]");
			throw exception;
		}
		User user = new User();
		user.setUsername(username);
		user.setPasswordHash(hashPassword(password));
		user.setName(name);
		user.setRole(User.ROLE_CUSTOMER);
		userDao.createUser(user);
		return user;
	}

	private static void validateAccount(String username, String password, String name)
			throws UserException {
		if (username.trim().length() == 0 || username.length() > MAX_USERNAME_LENGTH) {
			throw new UserException(UserException.CODE_INVALID_USERNAME);
		}
		if (name.length() > MAX_NAME_LENGTH) {
			throw new UserException(UserException.CODE_INVALID_NAME);
		}
		if (password.length() < MIN_PASSWORD_LENGTH) {
			throw new UserException(UserException.CODE_INVALID_PASSWORD);
		}
	}

	public static String hashPassword(String password) {
		byte[] salt = new byte[16];
		RANDOM.nextBytes(salt);
		String saltHex = toHex(salt);
		return saltHex + ":" + sha256(saltHex + password);
	}

	private static boolean matches(String password, String stored) {
		if (stored == null) {
			return false;
		}
		int sep = stored.indexOf(':');
		if (sep < 0) {
			return false;
		}
		String saltHex = stored.substring(0, sep);
		byte[] expected = stored.substring(sep + 1).getBytes(StandardCharsets.US_ASCII);
		byte[] actual = sha256(saltHex + password).getBytes(StandardCharsets.US_ASCII);
		return MessageDigest.isEqual(expected, actual);
	}

	private static String sha256(String text) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return toHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	private static String toHex(byte[] bytes) {
		StringBuilder builder = new StringBuilder();
		for (byte b : bytes) {
			builder.append(String.format("%02x", b));
		}
		return builder.toString();
	}

	private UserDao getUserDao() {
		return DaoFactory.getInstance().getUserDao();
	}
}
