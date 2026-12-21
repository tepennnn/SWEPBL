/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package app.reservation;

import java.util.Date;
import java.util.List;

import util.DateUtil;
import app.AppException;
import app.ManagerFactory;
import domain.reservation.ReservationManager;
import domain.reservation.ReservationException;
import domain.room.RoomManager;
import domain.room.RoomException;

/**
 * Control class for Reserve Room (and the customer's view / edit / cancel of their bookings)
 *
 */
public class ReserveRoomControl {

	public String makeReservation(Date stayingDate) throws AppException {
		return makeReservation(stayingDate, null);
	}

	public String makeReservation(Date stayingDate, String customerId) throws AppException {
		//Permitting only one night so that change amount of availableQty is always -1
		int availableQtyOfChange = -1;
		try {
			//Update number of available rooms
			RoomManager roomManager = getRoomManager();
			roomManager.updateRoomAvailableQty(stayingDate, availableQtyOfChange);

			//Create reservation
			ReservationManager reservationManager = getReservationManager();
			String reservationNumber = reservationManager.createReservation(stayingDate, customerId);
			return reservationNumber;
		}
		catch (RoomException e) {
			throw wrap("Failed to reserve", e, e.getDetailMessages());
		}
		catch (ReservationException e) {
			throw wrap("Failed to reserve", e, e.getDetailMessages());
		}
	}

	public List getCustomerReservations(String customerId) throws AppException {
		try {
			return getReservationManager().getReservationsByCustomer(customerId);
		}
		catch (ReservationException e) {
			throw wrap("Failed to load reservations", e, e.getDetailMessages());
		}
	}

	public void cancelReservation(String reservationNumber, String customerId) throws AppException {
		try {
			Date stayingDate = getReservationManager().cancelReservation(reservationNumber, customerId);
			//Give the room back for that night
			getRoomManager().updateRoomAvailableQty(stayingDate, 1);
		}
		catch (ReservationException e) {
			throw wrap("Failed to cancel reservation", e, e.getDetailMessages());
		}
		catch (RoomException e) {
			throw wrap("Failed to cancel reservation", e, e.getDetailMessages());
		}
	}

	public void changeReservation(String reservationNumber, String customerId, Date newStayingDate)
			throws AppException {
		try {
			ReservationManager reservationManager = getReservationManager();
			Date oldStayingDate = reservationManager.getActiveReservation(reservationNumber,
					customerId).getStayingDate();
			if (DateUtil.convertToString(oldStayingDate).equals(
					DateUtil.convertToString(newStayingDate))) {
				return;
			}
			RoomManager roomManager = getRoomManager();
			//Take a room on the new date first: fails here if that night is full
			roomManager.updateRoomAvailableQty(newStayingDate, -1);
			reservationManager.changeStayingDate(reservationNumber, customerId, newStayingDate);
			roomManager.updateRoomAvailableQty(oldStayingDate, 1);
		}
		catch (ReservationException e) {
			throw wrap("Failed to change reservation", e, e.getDetailMessages());
		}
		catch (RoomException e) {
			throw wrap("Failed to change reservation", e, e.getDetailMessages());
		}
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
