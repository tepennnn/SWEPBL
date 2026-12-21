/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.reservation;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

import domain.DaoFactory;

/**
 * Manager for reservations<br>
 * 
 */
public class ReservationManager {
	
	public String createReservation(Date stayingDate) throws ReservationException,
			NullPointerException {
		return createReservation(stayingDate, null);
	}

	public String createReservation(Date stayingDate, String customerId)
			throws ReservationException, NullPointerException {
		if (stayingDate == null) {
			throw new NullPointerException("stayingDate");
		}

		Reservation reservation = new Reservation();
		String reservationNumber = generateReservationNumber();
		reservation.setReservationNumber(reservationNumber);
		reservation.setStayingDate(stayingDate);
		reservation.setStatus(Reservation.RESERVATION_STATUS_CREATE);
		reservation.setCustomerId(customerId);

		ReservationDao reservationDao = getReservationDao();
		reservationDao.createReservation(reservation);
		return reservationNumber;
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

	public Date consumeReservation(String reservationNumber) throws ReservationException,
			NullPointerException {
		if (reservationNumber == null) {
			throw new NullPointerException("reservationNumber");
		}

		ReservationDao reservationDao = getReservationDao();
		Reservation reservation = reservationDao.getReservation(reservationNumber);
		//If corresponding reservation does not exist
		if (reservation == null) {
			ReservationException exception = new ReservationException(
					ReservationException.CODE_RESERVATION_NOT_FOUND);
			exception.getDetailMessages().add("reservation_number[" + reservationNumber + "]");
			throw exception;
		}
		//If reservation has been consumed already
		if (reservation.getStatus().equals(Reservation.RESERVATION_STATUS_CONSUME)) {
			ReservationException exception = new ReservationException(
					ReservationException.CODE_RESERVATION_ALREADY_CONSUMED);
			exception.getDetailMessages().add("reservation_number[" + reservationNumber + "]");
			throw exception;
		}
		//If reservation has been cancelled or denied
		if (Reservation.RESERVATION_STATUS_CANCEL.equals(reservation.getStatus())) {
			ReservationException exception = new ReservationException(
					ReservationException.CODE_RESERVATION_NOT_ACTIVE);
			exception.getDetailMessages().add("reservation_number[" + reservationNumber + "]");
			throw exception;
		}

		Date stayingDate = reservation.getStayingDate();
		reservation.setStatus(Reservation.RESERVATION_STATUS_CONSUME);
		reservationDao.updateReservation(reservation);
		return stayingDate;
	}

	public Reservation getReservation(String reservationNumber) throws ReservationException {
		return getReservationDao().getReservation(reservationNumber);
	}

	public List getReservationsByCustomer(String customerId) throws ReservationException {
		return getReservationDao().getReservationsByCustomer(customerId);
	}

	/**
	 * Reservations waiting for check-in
	 */
	public List getPendingReservations() throws ReservationException {
		return getReservationDao().getReservationsByStatus(Reservation.RESERVATION_STATUS_CREATE);
	}

	/**
	 * Cancels a reservation that has not been checked in yet.
	 * 
	 * @param customerId owner to check against, or null to skip the check (staff denial)
	 * @return staying date of the cancelled reservation, so the room count can be restored
	 */
	public Date cancelReservation(String reservationNumber, String customerId)
			throws ReservationException {
		Reservation reservation = getActiveReservation(reservationNumber, customerId);
		reservation.setStatus(Reservation.RESERVATION_STATUS_CANCEL);
		getReservationDao().updateReservation(reservation);
		return reservation.getStayingDate();
	}

	/**
	 * Moves a reservation that has not been checked in yet to another staying date.
	 * 
	 * @return previous staying date
	 */
	public Date changeStayingDate(String reservationNumber, String customerId, Date newStayingDate)
			throws ReservationException {
		if (newStayingDate == null) {
			throw new NullPointerException("newStayingDate");
		}
		Reservation reservation = getActiveReservation(reservationNumber, customerId);
		Date oldStayingDate = reservation.getStayingDate();
		reservation.setStayingDate(newStayingDate);
		getReservationDao().updateReservation(reservation);
		return oldStayingDate;
	}

	/**
	 * Returns the reservation if it exists, is still in "create" status and (when customerId is
	 * given) belongs to that customer.
	 */
	public Reservation getActiveReservation(String reservationNumber, String customerId)
			throws ReservationException {
		if (reservationNumber == null) {
			throw new NullPointerException("reservationNumber");
		}
		Reservation reservation = getReservationDao().getReservation(reservationNumber);
		if (reservation == null) {
			ReservationException exception = new ReservationException(
					ReservationException.CODE_RESERVATION_NOT_FOUND);
			exception.getDetailMessages().add("reservation_number[" + reservationNumber + "]");
			throw exception;
		}
		if (customerId != null && !customerId.equals(reservation.getCustomerId())) {
			ReservationException exception = new ReservationException(
					ReservationException.CODE_RESERVATION_NOT_OWNED);
			exception.getDetailMessages().add("reservation_number[" + reservationNumber + "]");
			throw exception;
		}
		if (!Reservation.RESERVATION_STATUS_CREATE.equals(reservation.getStatus())) {
			ReservationException exception = new ReservationException(
					ReservationException.CODE_RESERVATION_NOT_ACTIVE);
			exception.getDetailMessages().add("reservation_number[" + reservationNumber + "]");
			throw exception;
		}
		return reservation;
	}

	private ReservationDao getReservationDao() {
		return DaoFactory.getInstance().getReservationDao();
	}
}
