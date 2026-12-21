package app.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import util.DateUtil;
import app.AppException;
import app.checkin.CheckInRoomControl;
import app.checkout.CheckOutRoomControl;
import domain.payment.Payment;
import domain.reservation.Reservation;
import domain.user.User;

/**
 * Hotel staff screen.<br>
 * Check-in tab: confirm or deny booked reservations.<br>
 * Check-out tab: confirm payment of a staying guest, then check them out.
 */
class StaffPanel extends JPanel {

	private final CheckInRoomControl checkInRoomControl = new CheckInRoomControl();

	private final CheckOutRoomControl checkOutRoomControl = new CheckOutRoomControl();

	private final DefaultTableModel checkInModel = GUI.readOnlyModel(new Object[] { "No.",
			"Customer", "Room", "Check-in", "Check-out", "Guests" });

	private final JTable checkInTable = new JTable(checkInModel);

	private final List<Reservation> checkInRows = new ArrayList<Reservation>();

	private final JButton confirmCheckInButton = new JButton("Confirm check-in");

	private final JButton denyCheckInButton = new JButton("Deny");

	private final DefaultTableModel checkOutModel = GUI.readOnlyModel(new Object[] { "No.",
			"Room", "Customer", "Check-in", "Check-out", "Amount (yen)", "Payment" });

	private final JTable checkOutTable = new JTable(checkOutModel);

	private final List<Reservation> checkOutRows = new ArrayList<Reservation>();

	/** Payment of each check-out row (null if none was recorded) */
	private final List<Payment> checkOutPayments = new ArrayList<Payment>();

	private final JButton confirmPaymentButton = new JButton("Confirm payment");

	private final JButton checkOutButton = new JButton("Check out");

	private final JTabbedPane tabs = new JTabbedPane();

	StaffPanel(GUI gui, User user) {
		super(new BorderLayout());
		add(new HeaderBar(gui, user, "Front desk"), BorderLayout.NORTH);

		GUI.columnWidths(checkInTable, 130, 120, 60, 95, 95, 60);
		GUI.columnWidths(checkOutTable, 130, 60, 120, 95, 95, 100, 80);
		tabs.addTab("Check-in", buildTab(checkInTable, confirmCheckInButton, denyCheckInButton));
		tabs.addTab("Check-out", buildTab(checkOutTable, checkOutButton, confirmPaymentButton));
		tabs.addChangeListener(e -> refreshSelectedTab());
		add(tabs, BorderLayout.CENTER);

		confirmCheckInButton.addActionListener(e -> confirmCheckIn());
		denyCheckInButton.addActionListener(e -> denyCheckIn());
		checkInTable.getSelectionModel().addListSelectionListener(e -> updateCheckInButtons());
		confirmPaymentButton.addActionListener(e -> confirmPayment());
		checkOutButton.addActionListener(e -> checkOut());
		checkOutTable.getSelectionModel().addListSelectionListener(e -> updateCheckOutButtons());

		refreshCheckIn();
	}

	/**
	 * Table with Refresh and the given buttons (rightmost first) under it
	 */
	private JPanel buildTab(JTable table, JButton primary, JButton secondary) {
		JPanel panel = new JPanel(new BorderLayout());
		panel.add(GUI.tableScroll(table), BorderLayout.CENTER);
		JButton refresh = new JButton("Refresh");
		refresh.addActionListener(e -> refreshSelectedTab());
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		buttons.add(refresh);
		buttons.add(secondary);
		buttons.add(primary);
		panel.add(buttons, BorderLayout.SOUTH);
		return panel;
	}

	private void refreshSelectedTab() {
		if (tabs.getSelectedIndex() == 0) {
			refreshCheckIn();
		}
		else {
			refreshCheckOut();
		}
	}

	private static String customerLabel(Reservation reservation) {
		return reservation.getCustomerId() != null ? reservation.getCustomerId() : "(walk-in)";
	}

	// ---------------------------------------------------------------- check-in

	private void refreshCheckIn() {
		checkInModel.setRowCount(0);
		checkInRows.clear();
		try {
			for (Reservation reservation : checkInRoomControl.getPendingReservations()) {
				checkInRows.add(reservation);
				checkInModel.addRow(new Object[] { reservation.getReservationNumber(),
						customerLabel(reservation), reservation.getRoomNumber(),
						DateUtil.convertToString(reservation.getCheckInDate()),
						DateUtil.convertToString(reservation.getCheckOutDate()),
						reservation.getGuests() });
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
		Reservation reservation = checkInRows.get(row);
		String number = reservation.getReservationNumber();
		if (!GUI.confirm(this, "Check in reservation " + number + " ("
				+ customerLabel(reservation) + ") to room " + reservation.getRoomNumber() + "?")) {
			return;
		}
		try {
			String roomNumber = checkInRoomControl.checkIn(number);
			refreshCheckIn();
			GUI.showInfo(this, "Check-in completed.\nRoom: " + roomNumber);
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
		String number = checkInRows.get(row).getReservationNumber();
		if (!GUI.confirm(this, "Deny check-in for reservation " + number
				+ "?\nThe reservation will be closed and its room freed.")) {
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

	private void refreshCheckOut() {
		refreshCheckOut(null);
	}

	/**
	 * Reloads the table and selects the reservation with the given number, if any
	 */
	private void refreshCheckOut(String selectNumber) {
		checkOutModel.setRowCount(0);
		checkOutRows.clear();
		checkOutPayments.clear();
		try {
			for (Reservation reservation : checkOutRoomControl.getCheckedInReservations()) {
				Payment payment = checkOutRoomControl.getPayment(reservation.getReservationNumber());
				checkOutRows.add(reservation);
				checkOutPayments.add(payment);
				checkOutModel.addRow(new Object[] { reservation.getReservationNumber(),
						reservation.getRoomNumber(), customerLabel(reservation),
						DateUtil.convertToString(reservation.getCheckInDate()),
						DateUtil.convertToString(reservation.getCheckOutDate()),
						payment != null ? GUI.yen(payment.getAmount()) : "-",
						payment != null && payment.isPaid() ? "Paid" : "Unpaid" });
				if (reservation.getReservationNumber().equals(selectNumber)) {
					int last = checkOutRows.size() - 1;
					checkOutTable.setRowSelectionInterval(last, last);
				}
			}
		}
		catch (AppException e) {
			GUI.showError(this, e);
		}
		updateCheckOutButtons();
	}

	private void updateCheckOutButtons() {
		int row = checkOutTable.getSelectedRow();
		Payment payment = row >= 0 ? checkOutPayments.get(row) : null;
		confirmPaymentButton.setEnabled(payment != null && !payment.isPaid());
		checkOutButton.setEnabled(payment != null && payment.isPaid());
	}

	private void confirmPayment() {
		int row = checkOutTable.getSelectedRow();
		if (row < 0) {
			return;
		}
		Reservation reservation = checkOutRows.get(row);
		String number = reservation.getReservationNumber();
		if (!GUI.confirm(this, "Confirm that the guest in room " + reservation.getRoomNumber()
				+ " paid " + checkOutModel.getValueAt(row, 5) + " yen?")) {
			return;
		}
		try {
			checkOutRoomControl.confirmPayment(number);
			refreshCheckOut(number);
		}
		catch (AppException e) {
			GUI.showError(this, e);
			refreshCheckOut(number);
		}
	}

	private void checkOut() {
		int row = checkOutTable.getSelectedRow();
		if (row < 0) {
			return;
		}
		String roomNumber = checkOutRows.get(row).getRoomNumber();
		if (!GUI.confirm(this, "Check out room " + roomNumber + "?")) {
			return;
		}
		try {
			checkOutRoomControl.checkOut(roomNumber);
			refreshCheckOut();
			GUI.showInfo(this, "Check-out completed. Room " + roomNumber + " is free again.");
		}
		catch (AppException e) {
			GUI.showError(this, e);
			refreshCheckOut();
		}
	}
}
