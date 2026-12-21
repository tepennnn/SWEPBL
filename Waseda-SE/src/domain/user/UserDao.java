package domain.user;

/**
 * Interface for accessing to User Data Object<br>
 * Customers and staff live in separate tables; role selects which one.
 */
public interface UserDao {

	public User getUser(String role, String username) throws UserException;

	public void createUser(User user) throws UserException;
}
