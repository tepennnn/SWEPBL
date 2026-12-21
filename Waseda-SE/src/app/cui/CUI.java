/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package app.cui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Date;

import util.DateUtil;
import app.AppException;
import app.checkin.CheckInRoomForm;
import app.checkout.CheckOutRoomForm;
import app.reservation.ReserveRoomForm;
import domain.DbSchema;
import domain.payment.Payment;
import domain.payment.PaymentMethod;
import domain.reservation.Reservation;

/**
 * CUI class for Hotel Reservation Systems
 *
 */
public class CUI {

	private static final String LINE_SEPARATOR = System.getProperty("line.separator");

	private BufferedReader reader;

	CUI() {
		reader = new BufferedReader(new InputStreamReader(System.in));
	}

	private void execute() throws IOException {
		try {
			while (true) {
				int selectMenu;
				System.out.println("");
				System.out.println("Menu");
				System.out.println("1: Reservation");
				System.out.println("2: Check-in");
				System.out.println("3: Check-out");
				System.out.println("9: End");
				System.out.print("> ");

				try {
					String menu = reader.readLine();
					selectMenu = Integer.parseInt(menu);
				}
				catch (NumberFormatException e) {
					selectMenu = 4;
				}

				if (selectMenu == 9) {
					break;
				}

				try {
					switch (selectMenu) {
						case 1:
							reserveRoom();
							break;
						case 2:
							checkInRoom();
							break;
						case 3:
							checkOutRoom();
							break;
					}
				}
				catch (AppException e) {
					System.err.println("Error");
					System.err.println(e.getFormattedDetailMessages(LINE_SEPARATOR));
				}
			}
			System.out.println("Ended");
		}
		finally {
			reader.close();
		}
	}

	private void reserveRoom() throws IOException, AppException {
		Date checkInDate = readDate("Input check-in date in the form of yyyy/mm/dd");
		if (checkInDate == null) {
			return;
		}
		Date checkOutDate = readDate("Input check-out date in the form of yyyy/mm/dd");
		if (checkOutDate == null) {
			return;
		}
		System.out.println("Input number of guests");
		System.out.print("> ");
		String guestsStr = reader.readLine();
		int guests;
		try {
			guests = Integer.parseInt(guestsStr != null ? guestsStr.trim() : "");
		}
		catch (NumberFormatException e) {
			System.out.println("Invalid input");
			return;
		}

		ReserveRoomForm reserveRoomForm = new ReserveRoomForm();
		reserveRoomForm.setCheckInDate(checkInDate);
		reserveRoomForm.setCheckOutDate(checkOutDate);
		reserveRoomForm.setGuests(guests);
		Reservation reservation = reserveRoomForm.submitReservation();

		System.out.println("Reservation has been completed.");
		System.out.println("Stay is from " + DateUtil.convertToString(checkInDate) + " to "
				+ DateUtil.convertToString(checkOutDate) + " (" + reservation.nights()
				+ (reservation.nights() == 1 ? " night)." : " nights)."));
		System.out.println("Room number is " + reservation.getRoomNumber() + ".");
		System.out.println("Total is " + reserveRoomForm.getTotalPrice(reservation) + " yen.");
		System.out.println("Reservation number is " + reservation.getReservationNumber() + ".");
	}

	/**
	 * Returns null (after telling the user) when the input is not a valid date
	 */
	private Date readDate(String prompt) throws IOException {
		System.out.println(prompt);
		System.out.print("> ");
		Date date = DateUtil.convertToDate(reader.readLine());
		if (date == null) {
			System.out.println("Invalid input");
		}
		return date;
	}

	private void checkInRoom() throws IOException, AppException {
		System.out.println("Input reservation number");
		System.out.print("> ");

		String reservationNumber = reader.readLine();

		if (reservationNumber == null || reservationNumber.length() == 0) {
			System.out.println("Invalid reservation number");
			return;
		}

		CheckInRoomForm checkInRoomForm = new CheckInRoomForm();
		checkInRoomForm.setReservationNumber(reservationNumber);

		String roomNumber = checkInRoomForm.checkIn();
		System.out.println("Check-in has been completed.");
		System.out.println("Room number is " + roomNumber + ".");

	}

	private void checkOutRoom() throws IOException, AppException {
		System.out.println("Input room number");
		System.out.print("> ");

		String roomNumber = reader.readLine();

		if (roomNumber == null || roomNumber.length() == 0) {
			System.out.println("Invalid room number");
			return;
		}

		CheckOutRoomForm checkoutRoomForm = new CheckOutRoomForm();
		checkoutRoomForm.setRoomNumber(roomNumber);
		Reservation stay = checkoutRoomForm.getStay();
		Payment payment = checkoutRoomForm.getPayment(stay);
		System.out.println("Stay is from " + DateUtil.convertToString(stay.getCheckInDate())
				+ " to " + DateUtil.convertToString(stay.getCheckOutDate()) + ".");
		while (payment != null && !payment.isPaid()) {
			System.out.println("Fee is " + payment.getAmount() + " yen. Payment method is "
					+ payment.getMethod().getLabel() + ".");
			System.out.println("Has the guest paid? (y: yes, n: cancel check-out, m: change payment method)");
			System.out.print("> ");
			String answer = reader.readLine();
			if (answer != null && answer.trim().equalsIgnoreCase("y")) {
				checkoutRoomForm.confirmPayment(stay);
			}
			else if (answer != null && answer.trim().equalsIgnoreCase("m")) {
				changePaymentMethod(checkoutRoomForm, stay);
			}
			else {
				System.out.println("Check-out has been cancelled. The room stays occupied.");
				return;
			}
			payment = checkoutRoomForm.getPayment(stay);
		}
		checkoutRoomForm.checkOut();
		System.out.println("Check-out has been completed.");
	}

	private void changePaymentMethod(CheckOutRoomForm checkoutRoomForm, Reservation stay)
			throws IOException, AppException {
		PaymentMethod[] methods = PaymentMethod.values();
		System.out.println("Select payment method");
		for (int i = 0; i < methods.length; i++) {
			System.out.println((i + 1) + ": " + methods[i].getLabel());
		}
		System.out.print("> ");
		String input = reader.readLine();
		for (int i = 0; i < methods.length; i++) {
			if (input != null && input.trim().equals(String.valueOf(i + 1))) {
				checkoutRoomForm.changePaymentMethod(stay, methods[i]);
				return;
			}
		}
		System.out.println("Invalid input");
	}

	public static void main(String[] args) throws Exception {
		try {
			DbSchema.ensure();
		}
		catch (DbSchema.OutdatedSchemaException e) {
			System.err.println(e.getMessage());
			System.exit(1);
		}
		CUI cui = new CUI();
		cui.execute();
	}
}
