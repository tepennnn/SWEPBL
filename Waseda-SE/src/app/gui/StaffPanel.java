package app.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Iterator;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;

import util.DateUtil;
import app.AppException;
import app.checkin.CheckInRoomControl;
import app.checkout.CheckOutRoomControl;
import domain.payment.Payment;
import domain.reservation.Reservation;
import domain.room.Room;
import domain.user.User;

/**
 * Hotel staff screen.<br>
 * Check-in tab: confirm or deny pending reservations.<br>
 * Check-out tab: confirm payment for an occupied room, then check it out.
 */
class StaffPanel extends JPanel {

	private static final String PAID = "Paid";

	private static final String UNPAID = "Unpaid";

	private final CheckInRoomControl checkInRoomControl = new CheckInRoomControl();

	private final CheckOutRoomControl checkOutRoomControl = new CheckOutRoomControl();

	private final DefaultTableModel checkInModel = readOnlyModel(new Object[] {
			"Reservation number", "Staying date", "Customer" });

	private final JTable checkInTable = new JTable(checkInModel);

	private final JButton confirmCheckInButton = new JButton("Confirm check-in");

	private final JButton denyCheckInButton = new JButton("Deny");

	private final DefaultTableModel checkOutModel = readOnlyModel(new Object[] { "Room",
			"Staying date", "Amount (yen)", "Payment" });

	private final JTable checkOutTable = new JTable(checkOutModel);

	private final JButton confirmPaymentButton = new JButton("Confirm payment");

	private final JButton checkOutButton = new JButton("Check out");

	StaffPanel(GUI gui, User user) {
		super(new BorderLayout());
		add(new HeaderBar(gui, user, "Front desk"), BorderLayout.NORTH);

		final JTabbedPane tabs = new JTabbedPane();
		tabs.addTab("Check-in", buildCheckInTab());
		tabs.addTab("Check-out", buildCheckOutTab());
		tabs.addChangeListener(new ChangeListener() {
			public void stateChanged(ChangeEvent e) {
				if (tabs.getSelectedIndex() == 0) {
					refreshCheckIn();
				}
				else {
					refreshCheckOut();
				}
			}
		});
		add(tabs, BorderLayout.CENTER);

		refreshCheckIn();
	}

	// ---------------------------------------------------------------- check-in

	private JPanel buildCheckInTab() {
		JPanel panel = new JPanel(new BorderLayout());
		panel.add(tableScroll(checkInTable), BorderLayout.CENTER);

		JButton refresh = new JButton("Refresh");
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		buttons.add(refresh);
		buttons.add(denyCheckInButton);
		buttons.add(confirmCheckInButton);
		panel.add(buttons, BorderLayout.SOUTH);

		refresh.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				refreshCheckIn();
			}
		});
		confirmCheckInButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				confirmCheckIn();
			}
		});
		denyCheckInButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				denyCheckIn();
			}
		});
		checkInTable.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
			public void valueChanged(ListSelectionEvent e) {
				updateCheckInButtons();
			}
		});
		return panel;
	}

	private void refreshCheckIn() {
		checkInModel.setRowCount(0);
		try {
			List reservations = checkInRoomControl.getPendingReservations();
			for (Iterator it = reservations.iterator(); it.hasNext();) {
				Reservation reservation = (Reservation) it.next();
				checkInModel.addRow(new Object[] { reservation.getReservationNumber(),
						DateUtil.convertToString(reservation.getStayingDate()),
						reservation.getCustomerId() != null ? reservation.getCustomerId() : "(walk-in)" });
			}
		}
		catch (AppException e) {
			GUI.showError(this, e);
		}
		updateCheckInButtons();
	}

	private void updateCheckInButtons() {
		boolean selected = checkInTable.getSelectedRow() >= 0;
		confirmCheckInButton.setEnabled(selected);
		denyCheckInButton.setEnabled(selected);
	}

	private void confirmCheckIn() {
		int row = checkInTable.getSelectedRow();
		if (row < 0) {
			return;
		}
		String number = (String) checkInModel.getValueAt(row, 0);
		if (!GUI.confirm(this, "Check in reservation " + number + " (" + checkInModel.getValueAt(row, 2) + ")?")) {
			return;
		}
		try {
			String roomNumber = checkInRoomControl.checkIn(number);
			refreshCheckIn();
			GUI.showInfo(this, "Check-in completed.\nAssigned room: " + roomNumber);
		}
		catch (AppException e) {
			GUI.showError(this, e);
			refreshCheckIn();
		}
	}

	private void denyCheckIn() {
		int row = checkInTable.getSelectedRow();
		if (row < 0) {
			return;
		}
		String number = (String) checkInModel.getValueAt(row, 0);
		if (!GUI.confirm(this, "Deny check-in for reservation " + number
				+ "?\nThe reservation will be cancelled.")) {
			return;
		}
		try {
			checkInRoomControl.denyCheckIn(number);
			refreshCheckIn();
		}
		catch (AppException e) {
			GUI.showError(this, e);
			refreshCheckIn();
		}
	}

	// --------------------------------------------------------------- check-out

	private JPanel buildCheckOutTab() {
		JPanel panel = new JPanel(new BorderLayout());
		panel.add(tableScroll(checkOutTable), BorderLayout.CENTER);

		JButton refresh = new JButton("Refresh");
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		buttons.add(refresh);
		buttons.add(confirmPaymentButton);
		buttons.add(checkOutButton);
		panel.add(buttons, BorderLayout.SOUTH);

		refresh.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				refreshCheckOut();
			}
		});
		confirmPaymentButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				confirmPayment();
			}
		});
		checkOutButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				checkOut();
			}
		});
		checkOutTable.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
			public void valueChanged(ListSelectionEvent e) {
				updateCheckOutButtons();
			}
		});
		return panel;
	}

	private void refreshCheckOut() {
		checkOutModel.setRowCount(0);
		try {
			List rooms = checkOutRoomControl.getOccupiedRooms();
			for (Iterator it = rooms.iterator(); it.hasNext();) {
				Room room = (Room) it.next();
				Payment payment = checkOutRoomControl.getPayment(room);
				checkOutModel.addRow(new Object[] {
						room.getRoomNumber(),
						DateUtil.convertToString(room.getStayingDate()),
						payment != null ? String.valueOf(payment.getAmount()) : "-",
						payment != null && Payment.PAYMENT_STATUS_CONSUME.equals(payment.getStatus()) ? PAID
								: UNPAID });
			}
		}
		catch (AppException e) {
			GUI.showError(this, e);
		}
		updateCheckOutButtons();
	}

	private void updateCheckOutButtons() {
		int row = checkOutTable.getSelectedRow();
		boolean paid = row >= 0 && PAID.equals(checkOutModel.getValueAt(row, 3));
		confirmPaymentButton.setEnabled(row >= 0 && !paid);
		checkOutButton.setEnabled(paid);
	}

	private void confirmPayment() {
		int row = checkOutTable.getSelectedRow();
		if (row < 0) {
			return;
		}
		String roomNumber = (String) checkOutModel.getValueAt(row, 0);
		if (!GUI.confirm(this, "Confirm that the customer in room " + roomNumber + " paid "
				+ checkOutModel.getValueAt(row, 2) + " yen?")) {
			return;
		}
		try {
			checkOutRoomControl.confirmPayment(roomNumber);
			refreshCheckOut();
			reselect(roomNumber);
		}
		catch (AppException e) {
			GUI.showError(this, e);
			refreshCheckOut();
		}
	}

	private void checkOut() {
		int row = checkOutTable.getSelectedRow();
		if (row < 0) {
			return;
		}
		String roomNumber = (String) checkOutModel.getValueAt(row, 0);
		if (!GUI.confirm(this, "Check out room " + roomNumber + "?")) {
			return;
		}
		try {
			checkOutRoomControl.checkOut(roomNumber);
			refreshCheckOut();
			GUI.showInfo(this, "Check-out completed. Room " + roomNumber + " is now vacant.");
		}
		catch (AppException e) {
			GUI.showError(this, e);
			refreshCheckOut();
		}
	}

	private void reselect(String roomNumber) {
		for (int i = 0; i < checkOutModel.getRowCount(); i++) {
			if (roomNumber.equals(checkOutModel.getValueAt(i, 0))) {
				checkOutTable.setRowSelectionInterval(i, i);
				return;
			}
		}
	}

	// ----------------------------------------------------------------- helpers

	private static DefaultTableModel readOnlyModel(Object[] columns) {
		return new DefaultTableModel(columns, 0) {
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
	}

	private static JScrollPane tableScroll(JTable table) {
		table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		table.setRowHeight(24);
		JScrollPane scroll = new JScrollPane(table);
		scroll.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createEmptyBorder(8, 8, 0, 8), scroll.getBorder()));
		return scroll;
	}
}
