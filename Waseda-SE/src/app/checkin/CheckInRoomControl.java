/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package app.checkin;

import java.util.List;

import app.AppException;
import app.ManagerFactory;
import domain.payment.PaymentException;
import domain.payment.PaymentManager;
import domain.reservation.Reservation;
import domain.reservation.ReservationException;
import domain.reservation.ReservationManager;
import domain.reservation.ReservationStatus;
import domain.room.Room;
import domain.room.RoomException;
import domain.room.RoomManager;

/**
 * Control class for Check-in Customer
 *
 */
public class CheckInRoomControl {

	/**
	 * Checks the guest in to the room of the reservation and opens the bill for the stay.
	 *
	 * @return room number
	 */
	public String checkIn(String reservationNumber) throws AppException {
		try {
			ReservationManager reservationManager = getReservationManager();
			Reservation reservation = reservationManager.getReservation(reservationNumber);
			reservationManager.requireStatusChange(reservation, ReservationStatus.CHECKED_IN);

			//Create payment: nights x price of the room
			Room room = getRoomManager().getRoom(reservation.getRoomNumber());
			getPaymentManager().createPayment(reservationNumber, room.priceFor(reservation.nights()));

			reservationManager.changeStatus(reservation, ReservationStatus.CHECKED_IN);
			return reservation.getRoomNumber();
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
	 * Reservations waiting for check-in
	 */
	public List<Reservation> getPendingReservations() throws AppException {
		try {
			return getReservationManager().getReservationsByStatus(ReservationStatus.BOOKED);
		}
		catch (ReservationException e) {
			throw wrap("Failed to load reservations", e, e.getDetailMessages());
		}
	}

	/**
	 * Staff refuses check-in; the room becomes free again for those dates
	 */
	public void denyCheckIn(String reservationNumber) throws AppException {
		try {
			ReservationManager reservationManager = getReservationManager();
			Reservation reservation = reservationManager.getReservation(reservationNumber);
			reservationManager.changeStatus(reservation, ReservationStatus.DENIED);
		}
		catch (ReservationException e) {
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
