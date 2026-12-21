/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package app.reservation;

import java.util.Date;
import java.util.List;
import java.util.Set;

import util.DateUtil;
import app.AppException;
import app.ManagerFactory;
import domain.reservation.Reservation;
import domain.reservation.ReservationException;
import domain.reservation.ReservationManager;
import domain.reservation.ReservationStatus;
import domain.room.Room;
import domain.room.RoomException;
import domain.room.RoomManager;

/**
 * Control class for Reserve Room (and the customer's view / edit / cancel of their bookings)<br>
 * A stay gets the lowest-numbered room that takes the guests and is free on all its nights.
 */
public class ReserveRoomControl {

	public Quote quote(Date checkInDate, Date checkOutDate, int guests) throws AppException {
		return quote(checkInDate, checkOutDate, guests, null);
	}

	/**
	 * Finds the room for the stay without booking it.
	 *
	 * @param excludeReservationNumber reservation being edited (its own room counts as free), or
	 *            null
	 */
	public Quote quote(Date checkInDate, Date checkOutDate, int guests,
			String excludeReservationNumber) throws AppException {
		try {
			Room room = findRoom(checkInDate, checkOutDate, guests, excludeReservationNumber);
			return new Quote(room, DateUtil.daysBetween(checkInDate, checkOutDate));
		}
		catch (ReservationException e) {
			throw wrap("Cannot book this stay", e, e.getDetailMessages());
		}
		catch (RoomException e) {
			throw wrap("Cannot book this stay", e, e.getDetailMessages());
		}
	}

	/**
	 * @param customerId username of the customer, or null for a reservation made at the desk
	 */
	public Reservation makeReservation(String customerId, Date checkInDate, Date checkOutDate,
			int guests) throws AppException {
		try {
			Room room = findRoom(checkInDate, checkOutDate, guests, null);
			return getReservationManager().createReservation(customerId, room.getRoomNumber(),
					checkInDate, checkOutDate, guests);
		}
		catch (ReservationException e) {
			throw wrap("Failed to reserve", e, e.getDetailMessages());
		}
		catch (RoomException e) {
			throw wrap("Failed to reserve", e, e.getDetailMessages());
		}
	}

	public List<Reservation> getCustomerReservations(String customerId) throws AppException {
		try {
			return getReservationManager().getReservationsByCustomer(customerId);
		}
		catch (ReservationException e) {
			throw wrap("Failed to load reservations", e, e.getDetailMessages());
		}
	}

	/**
	 * Price of the whole stay in the reservation's room
	 */
	public int getTotalPrice(Reservation reservation) throws AppException {
		return getRoom(reservation).priceFor(reservation.nights());
	}

	public Room getRoom(Reservation reservation) throws AppException {
		try {
			return getRoomManager().getRoom(reservation.getRoomNumber());
		}
		catch (RoomException e) {
			throw wrap("Failed to load room", e, e.getDetailMessages());
		}
	}

	/**
	 * Changes dates and guests of the customer's booking; the room is searched again, with the
	 * booking's current room counting as free.
	 */
	public Reservation changeReservation(String reservationNumber, String customerId,
			Date checkInDate, Date checkOutDate, int guests) throws AppException {
		try {
			ReservationManager reservationManager = getReservationManager();
			Reservation reservation = reservationManager.getCustomerReservation(reservationNumber,
					customerId);
			reservationManager.requireEditable(reservation);
			Room room = findRoom(checkInDate, checkOutDate, guests, reservationNumber);
			reservationManager.changeStay(reservation, room.getRoomNumber(), checkInDate,
					checkOutDate, guests);
			return reservation;
		}
		catch (ReservationException e) {
			throw wrap("Failed to change reservation", e, e.getDetailMessages());
		}
		catch (RoomException e) {
			throw wrap("Failed to change reservation", e, e.getDetailMessages());
		}
	}

	public void cancelReservation(String reservationNumber, String customerId) throws AppException {
		try {
			ReservationManager reservationManager = getReservationManager();
			Reservation reservation = reservationManager.getCustomerReservation(reservationNumber,
					customerId);
			reservationManager.changeStatus(reservation, ReservationStatus.CANCELLED);
		}
		catch (ReservationException e) {
			throw wrap("Failed to cancel reservation", e, e.getDetailMessages());
		}
	}

	private Room findRoom(Date checkInDate, Date checkOutDate, int guests,
			String excludeReservationNumber) throws ReservationException, RoomException {
		ReservationManager reservationManager = getReservationManager();
		reservationManager.validateStay(checkInDate, checkOutDate, guests);
		Set<String> blocked = reservationManager.getBlockedRoomNumbers(checkInDate, checkOutDate,
				excludeReservationNumber);
		return getRoomManager().findAvailableRoom(guests, blocked);
	}

	private AppException wrap(String message, Exception cause, List details) {
		AppException exception = new AppException(message, cause);
		exception.getDetailMessages().add(cause.getMessage());
		exception.getDetailMessages().addAll(details);
		return exception;
	}

	private RoomManager getRoomManager() {
		return ManagerFactory.getInstance().getRoomManager();
	}

	private ReservationManager getReservationManager() {
		return ManagerFactory.getInstance().getReservationManager();
	}
}
