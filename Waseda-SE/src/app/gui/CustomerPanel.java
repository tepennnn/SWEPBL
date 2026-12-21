package app.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;

import util.DateUtil;
import app.AppException;
import app.reservation.ReserveRoomControl;
import domain.reservation.Reservation;
import domain.user.User;

/**
 * Customer screen: view own reservations, book a new night, change the date or cancel
 */
class CustomerPanel extends JPanel {

	private final User user;

	private final ReserveRoomControl reserveRoomControl = new ReserveRoomControl();

	private final DefaultTableModel model = new DefaultTableModel(new Object[] {
			"Reservation number", "Staying date", "Status" }, 0) {
		public boolean isCellEditable(int row, int column) {
			return false;
		}
	};

	private final JTable table = new JTable(model);

	private final JButton changeButton = new JButton("Change date");

	private final JButton cancelButton = new JButton("Cancel reservation");

	CustomerPanel(GUI gui, User user) {
		super(new BorderLayout());
		this.user = user;
		add(new HeaderBar(gui, user, "My reservations"), BorderLayout.NORTH);

		table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		table.setRowHeight(24);
		JScrollPane scroll = new JScrollPane(table);
		scroll.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createEmptyBorder(0, 12, 0, 12), scroll.getBorder()));
		add(scroll, BorderLayout.CENTER);

		JButton bookButton = new JButton("Book a room");
		JButton refreshButton = new JButton("Refresh");
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		buttons.setBorder(BorderFactory.createEmptyBorder(4, 8, 8, 8));
		buttons.add(refreshButton);
		buttons.add(cancelButton);
		buttons.add(changeButton);
		buttons.add(bookButton);
		add(buttons, BorderLayout.SOUTH);

		bookButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				book();
			}
		});
		changeButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				changeDate();
			}
		});
		cancelButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				cancel();
			}
		});
		refreshButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				refresh();
			}
		});
		table.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
			public void valueChanged(ListSelectionEvent e) {
				updateButtons();
			}
		});

		refresh();
	}

	private void refresh() {
		model.setRowCount(0);
		try {
			List reservations = reserveRoomControl.getCustomerReservations(user.getUsername());
			for (Iterator it = reservations.iterator(); it.hasNext();) {
				Reservation reservation = (Reservation) it.next();
				model.addRow(new Object[] { reservation.getReservationNumber(),
						DateUtil.convertToString(reservation.getStayingDate()),
						statusLabel(reservation.getStatus()) });
			}
		}
		catch (AppException e) {
			GUI.showError(this, e);
		}
		updateButtons();
	}

	static String statusLabel(String status) {
		if (Reservation.RESERVATION_STATUS_CREATE.equals(status)) {
			return "Booked";
		}
		if (Reservation.RESERVATION_STATUS_CONSUME.equals(status)) {
			return "Checked in";
		}
		if (Reservation.RESERVATION_STATUS_CANCEL.equals(status)) {
			return "Cancelled";
		}
		return status;
	}

	private void updateButtons() {
		int row = table.getSelectedRow();
		boolean editable = row >= 0 && "Booked".equals(model.getValueAt(row, 2));
		changeButton.setEnabled(editable);
		cancelButton.setEnabled(editable);
	}

	private void book() {
		Date date = GUI.askFutureDate(this, "Arrival date for a one-night stay", null);
		if (date == null) {
			return;
		}
		try {
			String number = reserveRoomControl.makeReservation(date, user.getUsername());
			refresh();
			GUI.showInfo(this, "Reservation completed for " + DateUtil.convertToString(date)
					+ ".\nReservation number: " + number);
		}
		catch (AppException e) {
			GUI.showError(this, e);
		}
	}

	private void changeDate() {
		int row = table.getSelectedRow();
		if (row < 0) {
			return;
		}
		String number = (String) model.getValueAt(row, 0);
		Date current = DateUtil.convertToDate((String) model.getValueAt(row, 1));
		Date date = GUI.askFutureDate(this, "New staying date for reservation " + number, current);
		if (date == null) {
			return;
		}
		try {
			reserveRoomControl.changeReservation(number, user.getUsername(), date);
			refresh();
			GUI.showInfo(this, "Reservation " + number + " moved to " + DateUtil.convertToString(date) + ".");
		}
		catch (AppException e) {
			GUI.showError(this, e);
		}
	}

	private void cancel() {
		int row = table.getSelectedRow();
		if (row < 0) {
			return;
		}
		String number = (String) model.getValueAt(row, 0);
		if (!GUI.confirm(this, "Cancel reservation " + number + " on " + model.getValueAt(row, 1) + "?")) {
			return;
		}
		try {
			reserveRoomControl.cancelReservation(number, user.getUsername());
			refresh();
		}
		catch (AppException e) {
			GUI.showError(this, e);
		}
	}
}
