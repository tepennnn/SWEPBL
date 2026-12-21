package app.gui;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import domain.user.User;

/**
 * "Logged in as ..." bar with a log-out button, shown on top of both home screens
 */
class HeaderBar extends JPanel {

	HeaderBar(final GUI gui, User user, String screenName) {
		super(new BorderLayout());
		setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
		String who = user.getName() != null && user.getName().length() > 0 ? user.getName()
				: user.getUsername();
		JLabel label = new JLabel(screenName + "  -  " + who + " (" + user.getUsername() + ")");
		label.setFont(label.getFont().deriveFont(Font.BOLD, 15f));
		add(label, BorderLayout.WEST);

		JButton logout = new JButton("Log out");
		logout.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				gui.logout();
			}
		});
		add(logout, BorderLayout.EAST);
	}
}
