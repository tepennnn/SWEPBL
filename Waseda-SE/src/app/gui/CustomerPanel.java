package app.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import util.DateUtil;
import app.AppException;
import app.checkout.CheckOutRoomControl;
import app.reservation.Quote;
import app.reservation.ReserveRoomControl;
import domain.reservation.Reservation;
import domain.reservation.ReservationStatus;
import domain.room.Room;
import domain.user.User;

/**
 * Customer screen: own reservations; book, edit, cancel, and pay + check out
 */
class CustomerPanel extends JPanel {

	private final User user;

	private final ReserveRoomControl reserveRoomControl = new ReserveRoomControl();

	private final CheckOutRoomControl checkOutRoomControl = new CheckOutRoomControl();

	private final DefaultTableModel model = GUI.readOnlyModel(new Object[] { "Reservation no.",
			"Room", "Check-in", "Check-out", "Nights", "Guests", "Total (yen)", "Status" });

	private final JTable table = new JTable(model);

	/** Reservation shown in each table row */
	private final List<Reservation> rows = new ArrayList<Reservation>();

	private final JButton editButton = new JButton("Edit");

	private final JButton cancelButton = new JButton("Cancel booking");

	private final JButton checkOutButton = new JButton("Check out & pay");

	CustomerPanel(GUI gui, User user) {
		super(new BorderLayout());
		this.user = user;
		add(new HeaderBar(gui, user, "My reservations"), BorderLayout.NORTH);
		add(GUI.tableScroll(table), BorderLayout.CENTER);
		GUI.columnWidths(table, 130, 50, 95, 95, 55, 55, 95, 95);

		JButton bookButton = new JButton("Book a room");
		JButton refreshButton = new JButton("Refresh");
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		buttons.setBorder(BorderFactory.createEmptyBorder(4, 8, 8, 8));
		buttons.add(refreshButton);
		buttons.add(checkOutButton);
		buttons.add(cancelButton);
		buttons.add(editButton);
		buttons.add(bookButton);
		add(buttons, BorderLayout.SOUTH);

		bookButton.addActionListener(e -> openStayForm(null));
		editButton.addActionListener(e -> openStayForm(selected()));
		cancelButton.addActionListener(e -> cancel());
		checkOutButton.addActionListener(e -> checkOut());
		refreshButton.addActionListener(e -> refresh(null));
		table.getSelectionModel().addListSelectionListener(e -> updateButtons());

		refresh(null);
	}

	/**
	 * Reloads the table and selects the reservation with the given number, if any
	 */
	private void refresh(String selectNumber) {
		model.setRowCount(0);
		rows.clear();
		try {
			for (Reservation reservation : reserveRoomControl.getCustomerReservations(user.getUsername())) {
				int total = reserveRoomControl.getTotalPrice(reservation);
				rows.add(reservation);
				model.addRow(new Object[] { reservation.getReservationNumber(),
						reservation.getRoomNumber(),
						DateUtil.convertToString(reservation.getCheckInDate()),
						DateUtil.convertToString(reservation.getCheckOutDate()),
						reservation.nights(), reservation.getGuests(), GUI.yen(total),
						reservation.getStatus().getLabel() });
				if (reservation.getReservationNumber().equals(selectNumber)) {
					table.setRowSelectionInterval(rows.size() - 1, rows.size() - 1);
				}
			}
		}
		catch (AppException e) {
			GUI.showError(this, e);
		}
		updateButtons();
	}

	private Reservation selected() {
		int row = table.getSelectedRow();
		return row >= 0 ? rows.get(row) : null;
	}

	private void updateButtons() {
		Reservation reservation = selected();
		ReservationStatus status = reservation != null ? reservation.getStatus() : null;
		editButton.setEnabled(status != null && status.isEditable());
		cancelButton.setEnabled(status != null && status.canMoveTo(ReservationStatus.CANCELLED));
		checkOutButton.setEnabled(status != null
				&& status.canMoveTo(ReservationStatus.CHECKED_OUT));
	}

	/**
	 * Books a new stay (editing == null) or changes an existing one. The form opens again with
	 * the same input after an error, until the user books or cancels.
	 */
	private void openStayForm(Reservation editing) {
		StayForm form;
		String title;
		if (editing == null) {
			Date today = DateUtil.today();
			form = new StayForm(today, DateUtil.addDays(today, 1), 1);
			title = "Book a room";
		}
		else {
			form = new StayForm(editing.getCheckInDate(), editing.getCheckOutDate(),
					editing.getGuests());
			title = "Edit reservation " + editing.getReservationNumber();
		}
		String editingNumber = editing != null ? editing.getReservationNumber() : null;

		while (form.showDialog(this, title)) {
			Date checkIn = form.getCheckInDate();
			Date checkOut = form.getCheckOutDate();
			if (checkIn == null || checkOut == null) {
				GUI.showError(this, "Enter both dates as yyyy/mm/dd, for example "
						+ DateUtil.convertToString(DateUtil.today()) + ".");
				continue;
			}
			int guests = form.getGuests();
			try {
				Quote quote = reserveRoomControl.quote(checkIn, checkOut, guests, editingNumber);
				String question = editing == null ? "Book?" : "Change reservation "
						+ editingNumber + " to this?";
				if (!GUI.confirm(this, describe(quote) + "\n" + question)) {
					continue;
				}
				Reservation saved = editing == null ? reserveRoomControl.makeReservation(
						user.getUsername(), checkIn, checkOut, guests) : reserveRoomControl
						.changeReservation(editingNumber, user.getUsername(), checkIn, checkOut,
								guests);
				refresh(saved.getReservationNumber());
				GUI.showInfo(this, (editing == null ? "Booked." : "Reservation changed.")
						+ "\nReservation number: " + saved.getReservationNumber() + "\nRoom "
						+ saved.getRoomNumber() + ", " + DateUtil.convertToString(checkIn) + " - "
						+ DateUtil.convertToString(checkOut) + ", "
						+ GUI.yen(reserveRoomControl.getTotalPrice(saved)) + " yen");
				return;
			}
			catch (AppException e) {
				GUI.showError(this, e);
			}
		}
	}

	/**
	 * "Room 334 (2 persons), 3 nights x 12,000 = 36,000 yen."
	 */
	private static String describe(Quote quote) {
		Room room = quote.getRoom();
		return "Room " + room.getRoomNumber() + " (" + room.getCapacity()
				+ (room.getCapacity() == 1 ? " person" : " persons") + "), " + quote.getNights()
				+ (quote.getNights() == 1 ? " night" : " nights") + " x " + GUI.yen(room.getPrice())
				+ " = " + GUI.yen(quote.getTotalPrice()) + " yen.";
	}

	private void cancel() {
		Reservation reservation = selected();
		if (reservation == null) {
			return;
		}
		String number = reservation.getReservationNumber();
		if (!GUI.confirm(this, "Cancel reservation " + number + " (room "
				+ reservation.getRoomNumber() + ", "
				+ DateUtil.convertToString(reservation.getCheckInDate()) + " - "
				+ DateUtil.convertToString(reservation.getCheckOutDate()) + ")?")) {
			return;
		}
		try {
			reserveRoomControl.cancelReservation(number, user.getUsername());
			refresh(number);
		}
		catch (AppException e) {
			GUI.showError(this, e);
			refresh(number);
		}
	}

	private void checkOut() {
		int row = table.getSelectedRow();
		if (row < 0) {
			return;
		}
		Reservation reservation = rows.get(row);
		String number = reservation.getReservationNumber();
		String amount = (String) model.getValueAt(row, 6);
		if (!GUI.confirm(this, "Pay " + amount + " yen for room " + reservation.getRoomNumber()
				+ " and check out?")) {
			return;
		}
		try {
			checkOutRoomControl.customerCheckOut(number, user.getUsername());
			refresh(number);
			GUI.showInfo(this, "Paid " + amount + " yen. You have checked out of room "
					+ reservation.getRoomNumber() + ".\nThank you for staying with us.");
		}
		catch (AppException e) {
			GUI.showError(this, e);
			refresh(number);
		}
	}
}
