/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.reservation;

import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import util.DateUtil;
import domain.DaoFactory;
import domain.room.RoomType;

/**
 * Manager for reservations<br>
 * All status changes go through changeStatus, which only allows what ReservationStatus allows.
 */
public class ReservationManager {

	/**
	 * Checks a requested stay before a room is searched for it: check-out after check-in,
	 * check-in not in the past, and a number of guests some room can take.
	 */
	public void validateStay(Date checkInDate, Date checkOutDate, int guests)
			throws ReservationException {
		if (!checkOutDate.after(checkInDate)) {
			throw exception(ReservationException.CODE_INVALID_STAY_DATES, "check_in["
					+ DateUtil.convertToString(checkInDate) + "] check_out["
					+ DateUtil.convertToString(checkOutDate) + "]");
		}
		if (checkInDate.before(DateUtil.today())) {
			throw exception(ReservationException.CODE_CHECK_IN_DATE_PAST, "check_in["
					+ DateUtil.convertToString(checkInDate) + "]");
		}
		if (guests < 1 || guests > RoomType.maxCapacity()) {
			throw exception(ReservationException.CODE_INVALID_GUESTS, "guests[" + guests + "]");
		}
	}

	/**
	 * Rooms that are taken for at least one of the nights from checkInDate to checkOutDate.
	 *
	 * @param excludeReservationNumber reservation being edited (its own room does not count), or
	 *            null
	 */
	public Set<String> getBlockedRoomNumbers(Date checkInDate, Date checkOutDate,
			String excludeReservationNumber) throws ReservationException {
		Set<String> blocked = new HashSet<String>();
		List<Reservation> overlapping = getReservationDao().getReservationsOverlapping(
				checkInDate, checkOutDate);
		for (Reservation reservation : overlapping) {
			if (reservation.getStatus().blocksRoom()
					&& !reservation.getReservationNumber().equals(excludeReservationNumber)) {
				blocked.add(reservation.getRoomNumber());
			}
		}
		return blocked;
	}

	public Reservation createReservation(String customerId, String roomNumber, Date checkInDate,
			Date checkOutDate, int guests) throws ReservationException {
		Reservation reservation = new Reservation();
		reservation.setReservationNumber(generateReservationNumber());
		reservation.setCustomerId(customerId);
		reservation.setStatus(ReservationStatus.BOOKED);
		reservation.setRoomNumber(roomNumber);
		reservation.setCheckInDate(checkInDate);
		reservation.setCheckOutDate(checkOutDate);
		reservation.setGuests(guests);
		getReservationDao().createReservation(reservation);
		return reservation;
	}

	private synchronized String generateReservationNumber() {
		Calendar calendar = Calendar.getInstance();
		try {
			Thread.sleep(10);
		}
		catch (Exception e) {
		}
		return String.valueOf(calendar.getTimeInMillis());
	}

	/**
	 * Moves a reservation that is not checked in yet to another room, dates or number of guests.
	 */
	public void changeStay(Reservation reservation, String roomNumber, Date checkInDate,
			Date checkOutDate, int guests) throws ReservationException {
		requireEditable(reservation);
		reservation.setRoomNumber(roomNumber);
		reservation.setCheckInDate(checkInDate);
		reservation.setCheckOutDate(checkOutDate);
		reservation.setGuests(guests);
		getReservationDao().updateReservation(reservation);
	}

	public void requireEditable(Reservation reservation) throws ReservationException {
		if (!reservation.getStatus().isEditable()) {
			throw exception(ReservationException.CODE_STATUS_NOT_ALLOWED, "reservation_number["
					+ reservation.getReservationNumber() + "] status["
					+ reservation.getStatus().getCode() + "]");
		}
	}

	/**
	 * Throws unless the reservation may move to the next status; lets callers check before they
	 * do other work (such as taking a payment) that belongs to the change.
	 */
	public void requireStatusChange(Reservation reservation, ReservationStatus next)
			throws ReservationException {
		if (!reservation.getStatus().canMoveTo(next)) {
			throw exception(ReservationException.CODE_STATUS_NOT_ALLOWED, "reservation_number["
					+ reservation.getReservationNumber() + "] status["
					+ reservation.getStatus().getCode() + " -> " + next.getCode() + "]");
		}
	}

	public void changeStatus(Reservation reservation, ReservationStatus next)
			throws ReservationException {
		requireStatusChange(reservation, next);
		reservation.setStatus(next);
		getReservationDao().updateReservation(reservation);
	}

	public Reservation getReservation(String reservationNumber) throws ReservationException {
		Reservation reservation = getReservationDao().getReservation(reservationNumber);
		if (reservation == null) {
			throw exception(ReservationException.CODE_RESERVATION_NOT_FOUND, "reservation_number["
					+ reservationNumber + "]");
		}
		return reservation;
	}

	/**
	 * Same as getReservation, but only if the reservation belongs to the customer
	 */
	public Reservation getCustomerReservation(String reservationNumber, String customerId)
			throws ReservationException {
		Reservation reservation = getReservation(reservationNumber);
		if (customerId == null || !customerId.equals(reservation.getCustomerId())) {
			throw exception(ReservationException.CODE_RESERVATION_NOT_OWNED, "reservation_number["
					+ reservationNumber + "]");
		}
		return reservation;
	}

	/**
	 * The checked-in reservation of the room. If a guest of a back-to-back booking has checked in
	 * before the previous guest left, the earlier stay is returned.
	 */
	public Reservation getCheckedInReservation(String roomNumber) throws ReservationException {
		List<Reservation> reservations = getReservationDao().getReservationsByRoom(roomNumber,
				ReservationStatus.CHECKED_IN);
		if (reservations.isEmpty()) {
			throw exception(ReservationException.CODE_RESERVATION_NOT_FOUND, "room_number["
					+ roomNumber + "] status[" + ReservationStatus.CHECKED_IN.getCode() + "]");
		}
		return reservations.get(0);
	}

	public List<Reservation> getReservationsByCustomer(String customerId)
			throws ReservationException {
		return getReservationDao().getReservationsByCustomer(customerId);
	}

	public List<Reservation> getReservationsByStatus(ReservationStatus status)
			throws ReservationException {
		return getReservationDao().getReservationsByStatus(status);
	}

	private static ReservationException exception(int code, String detail) {
		ReservationException exception = new ReservationException(code);
		exception.getDetailMessages().add(detail);
		return exception;
	}

	private ReservationDao getReservationDao() {
		return DaoFactory.getInstance().getReservationDao();
	}
}
