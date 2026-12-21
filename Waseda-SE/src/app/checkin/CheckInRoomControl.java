/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package app.checkin;

import java.util.Date;
import java.util.List;

import app.AppException;
import app.ManagerFactory;
import domain.payment.PaymentManager;
import domain.payment.PaymentException;
import domain.reservation.ReservationManager;
import domain.reservation.ReservationException;
import domain.room.RoomManager;
import domain.room.RoomException;

/**
 * Control class for Check-in Customer
 *
 */
public class CheckInRoomControl {

	public String checkIn(String reservationNumber) throws AppException {
		try {
			//Consume reservation
			ReservationManager reservationManager = getReservationManager();
			Date stayingDate = reservationManager.consumeReservation(reservationNumber);

			//Assign room
			RoomManager roomManager = getRoomManager();
			String roomNumber = roomManager.assignCustomer(stayingDate);

			//Create payment
			PaymentManager paymentManager = getPaymentManager();
			paymentManager.createPayment(stayingDate, roomNumber);

			return roomNumber;
		}
		catch (ReservationException e) {
			throw wrap("Failed to check-in", e, e.getDetailMessages());
		}
		catch (RoomException e) {
			throw wrap("Failed to check-in", e, e.getDetailMessages());
		}
		catch (PaymentException e) {
			throw wrap("Failed to check-in", e, e.getDetailMessages());
		}
	}

	/**
	 * Reservations that have not been checked in, cancelled or denied yet
	 */
	public List getPendingReservations() throws AppException {
		try {
			return getReservationManager().getPendingReservations();
		}
		catch (ReservationException e) {
			throw wrap("Failed to load reservations", e, e.getDetailMessages());
		}
	}

	/**
	 * Staff refuses check-in: the reservation is cancelled and the night is freed up again
	 */
	public void denyCheckIn(String reservationNumber) throws AppException {
		try {
			Date stayingDate = getReservationManager().cancelReservation(reservationNumber, null);
			getRoomManager().updateRoomAvailableQty(stayingDate, 1);
		}
		catch (ReservationException e) {
			throw wrap("Failed to deny check-in", e, e.getDetailMessages());
		}
		catch (RoomException e) {
			throw wrap("Failed to deny check-in", e, e.getDetailMessages());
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

	private RoomManager getRoomManager() {
		return ManagerFactory.getInstance().getRoomManager();
	}

	private PaymentManager getPaymentManager() {
		return ManagerFactory.getInstance().getPaymentManager();
	}
}
