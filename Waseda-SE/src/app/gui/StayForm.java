package app.gui;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.text.ParseException;
import java.util.Date;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import util.DateUtil;
import domain.room.RoomType;

/**
 * Check-in date, check-out date and number of guests; used by both "Book a room" and "Edit".
 * Only parses the input: whether the stay is valid is decided by the reservation control.
 */
class StayForm extends JPanel {

	private final JTextField checkInField = new JTextField(10);

	private final JTextField checkOutField = new JTextField(10);

	private final JSpinner guestsSpinner;

	StayForm(Date checkInDate, Date checkOutDate, int guests) {
		super(new GridBagLayout());
		checkInField.setText(DateUtil.convertToString(checkInDate));
		checkOutField.setText(DateUtil.convertToString(checkOutDate));
		guestsSpinner = new JSpinner(new SpinnerNumberModel(guests, 1, RoomType.maxCapacity(), 1));
		((JSpinner.DefaultEditor) guestsSpinner.getEditor()).getTextField().setColumns(2);

		GridBagConstraints c = new GridBagConstraints();
		c.insets = new Insets(4, 4, 4, 4);
		c.anchor = GridBagConstraints.WEST;
		addRow(c, 0, "Check-in (yyyy/mm/dd)", checkInField);
		addRow(c, 1, "Check-out (yyyy/mm/dd)", checkOutField);
		addRow(c, 2, "Guests", guestsSpinner);
	}

	private void addRow(GridBagConstraints c, int row, String label, Component field) {
		c.gridy = row;
		c.gridx = 0;
		add(new JLabel(label), c);
		c.gridx = 1;
		add(field, c);
	}

	/**
	 * @return false if the user cancelled
	 */
	boolean showDialog(Component parent, String title) {
		return JOptionPane.showConfirmDialog(parent, this, title, JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
	}

	/**
	 * @return null if the text is not a yyyy/mm/dd date
	 */
	Date getCheckInDate() {
		return DateUtil.convertToDate(checkInField.getText().trim());
	}

	/**
	 * @return null if the text is not a yyyy/mm/dd date
	 */
	Date getCheckOutDate() {
		return DateUtil.convertToDate(checkOutField.getText().trim());
	}

	int getGuests() {
		try {
			guestsSpinner.commitEdit();
		}
		catch (ParseException e) {
			// keep the last valid value
		}
		return ((Integer) guestsSpinner.getValue()).intValue();
	}
}
