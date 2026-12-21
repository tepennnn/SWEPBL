package app.gui;

import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import app.AppException;
import app.login.LoginControl;
import domain.user.User;

/**
 * Username + password login, shared by both roles. Customers can also register here.
 */
class LoginPanel extends JPanel {

	private final GUI gui;

	private final LoginControl loginControl = new LoginControl();

	private final JLabel title = new JLabel("", JLabel.CENTER);

	private final JTextField usernameField = new JTextField(18);

	private final JPasswordField passwordField = new JPasswordField(18);

	private final JButton registerButton = new JButton("Create account");

	private String role;

	LoginPanel(final GUI gui) {
		super(new GridBagLayout());
		this.gui = gui;

		GridBagConstraints c = new GridBagConstraints();
		c.insets = new Insets(6, 6, 6, 6);
		c.gridx = 0;
		c.gridwidth = 2;
		title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
		add(title, c);

		c.gridwidth = 1;
		c.gridy = 1;
		c.anchor = GridBagConstraints.EAST;
		add(new JLabel("Username"), c);
		c.gridx = 1;
		c.anchor = GridBagConstraints.WEST;
		add(usernameField, c);

		c.gridx = 0;
		c.gridy = 2;
		c.anchor = GridBagConstraints.EAST;
		add(new JLabel("Password"), c);
		c.gridx = 1;
		c.anchor = GridBagConstraints.WEST;
		add(passwordField, c);

		JButton loginButton = new JButton("Log in");
		JButton backButton = new JButton("Back");
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
		buttons.add(backButton);
		buttons.add(loginButton);
		buttons.add(registerButton);
		c.gridx = 0;
		c.gridy = 3;
		c.gridwidth = 2;
		c.anchor = GridBagConstraints.CENTER;
		add(buttons, c);

		ActionListener login = new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				login();
			}
		};
		loginButton.addActionListener(login);
		passwordField.addActionListener(login);
		usernameField.addActionListener(login);
		backButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				gui.showWelcome();
			}
		});
		registerButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				register();
			}
		});
	}

	void prepare(String role) {
		this.role = role;
		boolean staff = User.ROLE_STAFF.equals(role);
		title.setText(staff ? "Hotel Staff Login" : "Customer Login");
		registerButton.setVisible(!staff);
		usernameField.setText("");
		passwordField.setText("");
	}

	/**
	 * Field to focus once the login card is visible
	 */
	Component getInitialFocus() {
		return usernameField;
	}

	private void login() {
		String username = usernameField.getText().trim();
		String password = new String(passwordField.getPassword());
		try {
			User user = loginControl.login(role, username, password);
			passwordField.setText("");
			gui.showHome(user);
		}
		catch (AppException e) {
			passwordField.setText("");
			GUI.showError(this, e);
		}
	}

	private void register() {
		JTextField username = new JTextField(16);
		JTextField name = new JTextField(16);
		JPasswordField password = new JPasswordField(16);
		JPasswordField confirm = new JPasswordField(16);
		JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
		form.add(new JLabel("Username"));
		form.add(username);
		form.add(new JLabel("Full name"));
		form.add(name);
		form.add(new JLabel("Password"));
		form.add(password);
		form.add(new JLabel("Confirm password"));
		form.add(confirm);

		int choice = JOptionPane.showConfirmDialog(this, form, "Create customer account",
				JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
		if (choice != JOptionPane.OK_OPTION) {
			return;
		}
		String user = username.getText().trim();
		String pass = new String(password.getPassword());
		if (user.length() == 0 || pass.length() < 4) {
			JOptionPane.showMessageDialog(this,
					"Username is required and the password needs at least 4 characters.", "Error",
					JOptionPane.ERROR_MESSAGE);
			return;
		}
		if (!pass.equals(new String(confirm.getPassword()))) {
			JOptionPane.showMessageDialog(this, "Passwords do not match.", "Error",
					JOptionPane.ERROR_MESSAGE);
			return;
		}
		try {
			loginControl.registerCustomer(user, pass, name.getText().trim());
			GUI.showInfo(this, "Account created. You can log in now.");
			usernameField.setText(user);
			passwordField.requestFocusInWindow();
		}
		catch (AppException e) {
			GUI.showError(this, e);
		}
	}
}
