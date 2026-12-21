/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package app.checkout;

import java.util.List;

import app.AppException;
import app.ManagerFactory;
import domain.payment.Payment;
import domain.payment.PaymentException;
import domain.payment.PaymentManager;
import domain.reservation.Reservation;
import domain.reservation.ReservationException;
import domain.reservation.ReservationManager;
import domain.reservation.ReservationStatus;

/**
 * Control class for Check-out Customer
 *
 */
public class CheckOutRoomControl {

	/**
	 * Checks out the guest staying in the room, taking the payment first if staff has not
	 * confirmed it yet.
	 */
	public void checkOut(String roomNumber) throws AppException {
		try {
			Reservation reservation = getReservationManager().getCheckedInReservation(roomNumber);
			payAndCheckOut(reservation);
		}
		catch (ReservationException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
		catch (PaymentException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
	}

	/**
	 * The customer pays (payment always succeeds) and checks out of their own reservation.
	 */
	public void customerCheckOut(String reservationNumber, String customerId) throws AppException {
		try {
			Reservation reservation = getReservationManager().getCustomerReservation(
					reservationNumber, customerId);
			payAndCheckOut(reservation);
		}
		catch (ReservationException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
		catch (PaymentException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
	}

	private void payAndCheckOut(Reservation reservation) throws ReservationException,
			PaymentException {
		ReservationManager reservationManager = getReservationManager();
		reservationManager.requireStatusChange(reservation, ReservationStatus.CHECKED_OUT);

		//Consume payment
		PaymentManager paymentManager = getPaymentManager();
		String reservationNumber = reservation.getReservationNumber();
		Payment payment = paymentManager.getPayment(reservationNumber);
		if (payment == null || !payment.isPaid()) {
			paymentManager.confirmPayment(reservationNumber);
		}

		reservationManager.changeStatus(reservation, ReservationStatus.CHECKED_OUT);
	}

	/**
	 * Staff confirms the customer has paid for the stay.
	 */
	public void confirmPayment(String reservationNumber) throws AppException {
		try {
			getPaymentManager().confirmPayment(reservationNumber);
		}
		catch (PaymentException e) {
			throw wrap("Failed to confirm payment", e, e.getDetailMessages());
		}
	}

	/**
	 * Guests currently staying, earliest check-in first
	 */
	public List<Reservation> getCheckedInReservations() throws AppException {
		try {
			return getReservationManager().getReservationsByStatus(ReservationStatus.CHECKED_IN);
		}
		catch (ReservationException e) {
			throw wrap("Failed to load reservations", e, e.getDetailMessages());
		}
	}

	/**
	 * Payment of the reservation, or null if it is not checked in yet
	 */
	public Payment getPayment(String reservationNumber) throws AppException {
		try {
			return getPaymentManager().getPayment(reservationNumber);
		}
		catch (PaymentException e) {
			throw wrap("Failed to load payment", e, e.getDetailMessages());
		}
	}

	private AppException wrap(String message, Exception cause, List details) {
		AppException exception = new AppException(message, cause);
		exception.getDetailMessages().add(cause.getMessage());
		exception.getDetailMessages().addAll(details);
		return exception;
	}

	private ReservationManager getReservationManager() {
		return ManagerFactory.getInstance().getReservationManager();
	}

	private PaymentManager getPaymentManager() {
		return ManagerFactory.getInstance().getPaymentManager();
	}
}
