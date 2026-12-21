package app.gui;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import domain.user.User;

/**
 * First screen: separate login buttons for customers and hotel staff
 */
class WelcomePanel extends JPanel {

	WelcomePanel(final GUI gui) {
		super(new GridBagLayout());
		GridBagConstraints c = new GridBagConstraints();
		c.gridx = 0;
		c.insets = new Insets(8, 8, 8, 8);
		c.fill = GridBagConstraints.HORIZONTAL;

		JLabel title = new JLabel("Hotel Reservation System", JLabel.CENTER);
		title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
		add(title, c);

		JLabel subtitle = new JLabel("Choose how you want to sign in", JLabel.CENTER);
		c.insets = new Insets(0, 8, 24, 8);
		add(subtitle, c);

		c.insets = new Insets(8, 8, 8, 8);
		JButton customer = bigButton("Customer Login");
		customer.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				gui.showLogin(User.ROLE_CUSTOMER);
			}
		});
		add(customer, c);

		JButton staff = bigButton("Hotel Staff Login");
		staff.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				gui.showLogin(User.ROLE_STAFF);
			}
		});
		add(staff, c);
	}

	private static JButton bigButton(String text) {
		JButton button = new JButton(text);
		button.setPreferredSize(new Dimension(260, 48));
		button.setFont(button.getFont().deriveFont(16f));
		return button;
	}
}
