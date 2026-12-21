/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package app.checkout;

import app.AppException;
import domain.payment.Payment;
import domain.payment.PaymentMethod;
import domain.reservation.Reservation;

/**
 * Form class for Check-out Customer
 *
 */
public class CheckOutRoomForm {

	private CheckOutRoomControl checkOutRoomControl = new CheckOutRoomControl();

	private CheckOutRoomControl getCheckOutRoomControl() {
		return checkOutRoomControl;
	}

	private String roomNumber;

	/**
	 * The stay in the room, to show before checking out
	 */
	public Reservation getStay() throws AppException {
		return getCheckOutRoomControl().getStay(roomNumber);
	}

	public Payment getPayment(Reservation stay) throws AppException {
		return getCheckOutRoomControl().getPayment(stay.getReservationNumber());
	}

	public void changePaymentMethod(Reservation stay, PaymentMethod method) throws AppException {
		getCheckOutRoomControl().changePaymentMethod(stay.getReservationNumber(), method);
	}

	public void confirmPayment(Reservation stay) throws AppException {
		getCheckOutRoomControl().confirmPayment(stay.getReservationNumber());
	}

	public void checkOut() throws AppException {
		CheckOutRoomControl checkOutRoomControl = getCheckOutRoomControl();
		checkOutRoomControl.checkOut(roomNumber);
	}

	public String getRoomNumber() {
		return roomNumber;
	}

	public void setRoomNumber(String roomNumber) {
		this.roomNumber = roomNumber;
	}

}
