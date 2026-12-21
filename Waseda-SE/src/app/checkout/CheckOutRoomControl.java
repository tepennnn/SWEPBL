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
import domain.payment.PaymentMethod;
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
	 * Staff checks out the guest staying in the room. The payment must be confirmed first.
	 */
	public void checkOut(String roomNumber) throws AppException {
		try {
			staffCheckOut(getReservationManager().getCheckedInReservation(roomNumber));
		}
		catch (ReservationException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
		catch (PaymentException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
	}

	/**
	 * Same as checkOut, for staff who picked the reservation instead of entering a room
	 */
	public void checkOutReservation(String reservationNumber) throws AppException {
		try {
			staffCheckOut(getReservationManager().getReservation(reservationNumber));
		}
		catch (ReservationException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
		catch (PaymentException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
	}

	private void staffCheckOut(Reservation reservation) throws ReservationException,
			PaymentException {
		ReservationManager reservationManager = getReservationManager();
		reservationManager.requireStatusChange(reservation, ReservationStatus.CHECKED_OUT);
		getPaymentManager().requirePaid(reservation.getReservationNumber());
		reservationManager.changeStatus(reservation, ReservationStatus.CHECKED_OUT);
	}

	/**
	 * The customer pays (payment always succeeds) and checks out of their own reservation.
	 *
	 * @param method ignored if staff has confirmed the payment already
	 */
	public void customerCheckOut(String reservationNumber, String customerId, PaymentMethod method)
			throws AppException {
		try {
			ReservationManager reservationManager = getReservationManager();
			Reservation reservation = reservationManager.getCustomerReservation(
					reservationNumber, customerId);
			reservationManager.requireStatusChange(reservation, ReservationStatus.CHECKED_OUT);

			//Consume payment, unless staff has confirmed it already
			PaymentManager paymentManager = getPaymentManager();
			Payment payment = paymentManager.getPayment(reservationNumber);
			if (payment == null || !payment.isPaid()) {
				paymentManager.payOnline(reservationNumber, method);
			}

			reservationManager.changeStatus(reservation, ReservationStatus.CHECKED_OUT);
		}
		catch (ReservationException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
		catch (PaymentException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
	}

	/**
	 * The stay that checkOut(roomNumber) would end
	 */
	public Reservation getStay(String roomNumber) throws AppException {
		try {
			return getReservationManager().getCheckedInReservation(roomNumber);
		}
		catch (ReservationException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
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
	 * Staff records that the guest wants to pay another way.
	 */
	public void changePaymentMethod(String reservationNumber, PaymentMethod method)
			throws AppException {
		try {
			getPaymentManager().changeMethod(reservationNumber, method);
		}
		catch (PaymentException e) {
			throw wrap("Failed to change payment method", e, e.getDetailMessages());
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
