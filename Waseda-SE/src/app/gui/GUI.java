package app.gui;

import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Date;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import util.DateUtil;
import app.AppException;
import domain.DbSchema;
import domain.user.User;

/**
 * GUI entry point for Hotel Reservation System.<br>
 * Welcome screen -> Customer login or Staff login -> the matching screen.
 */
public class GUI {

	private static final String CARD_WELCOME = "welcome";

	private static final String CARD_LOGIN = "login";

	private static final String CARD_HOME = "home";

	private final JFrame frame = new JFrame("Hotel Reservation System");

	private final CardLayout cards = new CardLayout();

	private final JPanel root = new JPanel(cards);

	private final LoginPanel loginPanel = new LoginPanel(this);

	private JPanel homePanel;

	private GUI() {
		root.add(new WelcomePanel(this), CARD_WELCOME);
		root.add(loginPanel, CARD_LOGIN);
		frame.setContentPane(root);
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		frame.setMinimumSize(new Dimension(720, 480));
		frame.setLocationRelativeTo(null);
	}

	void showWelcome() {
		cards.show(root, CARD_WELCOME);
	}

	void showLogin(String role) {
		loginPanel.prepare(role);
		cards.show(root, CARD_LOGIN);
	}

	void showHome(User user) {
		if (homePanel != null) {
			root.remove(homePanel);
		}
		homePanel = User.ROLE_STAFF.equals(user.getRole()) ? (JPanel) new StaffPanel(this, user)
				: new CustomerPanel(this, user);
		root.add(homePanel, CARD_HOME);
		cards.show(root, CARD_HOME);
	}

	void logout() {
		if (homePanel != null) {
			root.remove(homePanel);
			homePanel = null;
		}
		showWelcome();
	}

	JFrame getFrame() {
		return frame;
	}

	static void showError(Component parent, AppException e) {
		JOptionPane.showMessageDialog(parent, e.getFormattedDetailMessages("\n"), "Error",
				JOptionPane.ERROR_MESSAGE);
	}

	static void showInfo(Component parent, String message) {
		JOptionPane.showMessageDialog(parent, message, "Done", JOptionPane.INFORMATION_MESSAGE);
	}

	static boolean confirm(Component parent, String message) {
		return JOptionPane.showConfirmDialog(parent, message, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
	}

	/**
	 * Asks for a yyyy/MM/dd date that is today or later. Returns null if cancelled or invalid
	 * (an error is shown for invalid input).
	 */
	static Date askFutureDate(Component parent, String message, Date initial) {
		String input = (String) JOptionPane.showInputDialog(parent, message + " (yyyy/mm/dd)",
				"Staying date", JOptionPane.QUESTION_MESSAGE, null, null,
				DateUtil.convertToString(initial != null ? initial : new Date()));
		if (input == null) {
			return null;
		}
		Date date = DateUtil.convertToDate(input.trim());
		if (date == null) {
			JOptionPane.showMessageDialog(parent, "Invalid date: " + input, "Error",
					JOptionPane.ERROR_MESSAGE);
			return null;
		}
		if (date.before(DateUtil.getMidnightDate(new Date()))) {
			JOptionPane.showMessageDialog(parent, "The staying date cannot be in the past.",
					"Error", JOptionPane.ERROR_MESSAGE);
			return null;
		}
		return date;
	}

	public static void main(String[] args) {
		try {
			DbSchema.ensure();
		}
		catch (Exception e) {
			JOptionPane.showMessageDialog(null,
					"Could not connect to the database.\nStart the HSQLDB server (dev_program_DB/mydb/runServer.bat) first.\n\n"
							+ e.getMessage(), "Database error", JOptionPane.ERROR_MESSAGE);
			System.exit(1);
		}
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				try {
					UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
				}
				catch (Exception ignored) {
					// default look and feel is fine
				}
				GUI gui = new GUI();
				gui.showWelcome();
				gui.frame.setVisible(true);
			}
		});
	}
}
