/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.reservation;

import java.util.Date;
import java.util.List;

/**
 * Interface for accessing to Reservation Data Object<br>
 *
 */
public interface ReservationDao {

	public abstract Reservation getReservation(String reservationNumber)
			throws ReservationException;

	public abstract void updateReservation(Reservation reservation) throws ReservationException;

	public abstract void createReservation(Reservation reservation) throws ReservationException;

	public abstract List<Reservation> getReservationsByCustomer(String customerId)
			throws ReservationException;

	public abstract List<Reservation> getReservationsByStatus(ReservationStatus status)
			throws ReservationException;

	/**
	 * Reservations of the room in the given status, earliest check-in first
	 */
	public abstract List<Reservation> getReservationsByRoom(String roomNumber,
			ReservationStatus status) throws ReservationException;

	/**
	 * Reservations in any status whose stay overlaps the nights from checkIn to checkOut
	 */
	public abstract List<Reservation> getReservationsOverlapping(Date checkIn, Date checkOut)
			throws ReservationException;
}
