package domain.user;

/**
 * User entity (Person in the domain model).<br>
 * A user is either a Customer or a HotelStaff member, distinguished by role.
 */
public class User {

	public static final String ROLE_CUSTOMER = "customer";

	public static final String ROLE_STAFF = "staff";

	private String username;

	private String passwordHash;

	private String name;

	private String role;

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public void setPasswordHash(String passwordHash) {
		this.passwordHash = passwordHash;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getRole() {
		return role;
	}

	public void setRole(String role) {
		this.role = role;
	}
}
