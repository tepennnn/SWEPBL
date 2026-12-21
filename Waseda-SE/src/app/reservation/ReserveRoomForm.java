/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package app.reservation;

import java.util.Date;

import app.AppException;
import domain.reservation.Reservation;

/**
 * Form class for Reserve Room (reservations made at the desk, without a customer account)
 *
 */
public class ReserveRoomForm {

	private ReserveRoomControl reserveRoomHandler = new ReserveRoomControl();

	private Date checkInDate;

	private Date checkOutDate;

	private int guests;

	private ReserveRoomControl getReserveRoomHandler() {
		return reserveRoomHandler;
	}

	public Reservation submitReservation() throws AppException {
		ReserveRoomControl reserveRoomHandler = getReserveRoomHandler();
		return reserveRoomHandler.makeReservation(null, checkInDate, checkOutDate, guests);
	}

	public int getTotalPrice(Reservation reservation) throws AppException {
		return getReserveRoomHandler().getTotalPrice(reservation);
	}

	public Date getCheckInDate() {
		return checkInDate;
	}

	public void setCheckInDate(Date checkInDate) {
		this.checkInDate = checkInDate;
	}

	public Date getCheckOutDate() {
		return checkOutDate;
	}

	public void setCheckOutDate(Date checkOutDate) {
		this.checkOutDate = checkOutDate;
	}

	public int getGuests() {
		return guests;
	}

	public void setGuests(int guests) {
		this.guests = guests;
	}

}
