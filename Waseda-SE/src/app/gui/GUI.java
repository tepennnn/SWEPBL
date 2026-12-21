package app.gui;

import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;

import app.AppException;
import domain.Db;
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
		frame.setMinimumSize(new Dimension(900, 520));
		frame.setLocationRelativeTo(null);
	}

	/**
	 * Shows the card, then focuses the given component once the card is on screen. Panels are
	 * only removed after another card is shown, never while one of their components has focus.
	 */
	private void showCard(String card, final Component focus) {
		cards.show(root, card);
		if (focus != null) {
			SwingUtilities.invokeLater(new Runnable() {
				public void run() {
					focus.requestFocusInWindow();
				}
			});
		}
	}

	void showWelcome() {
		showCard(CARD_WELCOME, null);
	}

	void showLogin(String role) {
		loginPanel.prepare(role);
		showCard(CARD_LOGIN, loginPanel.getInitialFocus());
	}

	void showHome(User user) {
		JPanel previous = homePanel;
		homePanel = User.ROLE_STAFF.equals(user.getRole()) ? (JPanel) new StaffPanel(this, user)
				: new CustomerPanel(this, user);
		root.add(homePanel, CARD_HOME);
		showCard(CARD_HOME, null);
		if (previous != null) {
			root.remove(previous);
		}
	}

	void logout() {
		showWelcome();
		if (homePanel != null) {
			root.remove(homePanel);
			homePanel = null;
		}
	}

	JFrame getFrame() {
		return frame;
	}

	static void showError(Component parent, AppException e) {
		showError(parent, e.getFormattedDetailMessages("\n"));
	}

	static void showError(Component parent, String message) {
		JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
	}

	static void showInfo(Component parent, String message) {
		JOptionPane.showMessageDialog(parent, message, "Done", JOptionPane.INFORMATION_MESSAGE);
	}

	static boolean confirm(Component parent, String message) {
		return JOptionPane.showConfirmDialog(parent, message, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
	}

	/**
	 * 36000 -> "36,000"
	 */
	static String yen(int amount) {
		return String.format(Locale.US, "%,d", amount);
	}

	static DefaultTableModel readOnlyModel(Object[] columns) {
		return new DefaultTableModel(columns, 0) {
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
	}

	static void columnWidths(JTable table, int... widths) {
		for (int i = 0; i < widths.length; i++) {
			table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
		}
	}

	static JScrollPane tableScroll(JTable table) {
		table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		table.setRowHeight(24);
		table.getTableHeader().setReorderingAllowed(false);
		JScrollPane scroll = new JScrollPane(table);
		scroll.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createEmptyBorder(8, 8, 0, 8), scroll.getBorder()));
		return scroll;
	}

	public static void main(String[] args) {
		try {
			DbSchema.ensure();
		}
		catch (DbSchema.OutdatedSchemaException e) {
			JOptionPane.showMessageDialog(null, e.getMessage(), "Database needs to be recreated",
					JOptionPane.ERROR_MESSAGE);
			System.exit(1);
		}
		catch (Exception e) {
			JOptionPane.showMessageDialog(null, "Could not connect to the database (" + Db.getUrl()
					+ ").\nStart the HSQLDB server (dev_program_DB/mydb/runServer.bat) first.\n\n"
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
