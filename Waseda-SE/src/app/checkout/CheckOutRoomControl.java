/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package app.checkout;

import java.util.List;

import app.AppException;
import app.ManagerFactory;
import domain.payment.Payment;
import domain.payment.PaymentManager;
import domain.payment.PaymentException;
import domain.room.Room;
import domain.room.RoomManager;
import domain.room.RoomException;

/**
 * Control class for Check-out Customer
 *
 */
public class CheckOutRoomControl {

	/**
	 * Consumes the payment (if staff has not confirmed it yet) and clears the room.
	 */
	public void checkOut(String roomNumber) throws AppException {
		try {
			Room room = getOccupiedRoom(roomNumber);

			//Consume payment
			PaymentManager paymentManager = getPaymentManager();
			Payment payment = paymentManager.getPayment(room.getStayingDate(), roomNumber);
			if (payment == null || !Payment.PAYMENT_STATUS_CONSUME.equals(payment.getStatus())) {
				paymentManager.consumePayment(room.getStayingDate(), roomNumber);
			}

			//Clear room
			getRoomManager().removeCustomer(roomNumber);
		}
		catch (RoomException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
		catch (PaymentException e) {
			throw wrap("Failed to check-out", e, e.getDetailMessages());
		}
	}

	/**
	 * Staff confirms the customer has paid for the stay in this room.
	 */
	public void confirmPayment(String roomNumber) throws AppException {
		try {
			Room room = getOccupiedRoom(roomNumber);
			getPaymentManager().consumePayment(room.getStayingDate(), roomNumber);
		}
		catch (RoomException e) {
			throw wrap("Failed to confirm payment", e, e.getDetailMessages());
		}
		catch (PaymentException e) {
			throw wrap("Failed to confirm payment", e, e.getDetailMessages());
		}
	}

	public List getOccupiedRooms() throws AppException {
		try {
			return getRoomManager().getOccupiedRooms();
		}
		catch (RoomException e) {
			throw wrap("Failed to load rooms", e, e.getDetailMessages());
		}
	}

	/**
	 * Payment for the current stay in the room, or null if none was recorded
	 */
	public Payment getPayment(Room room) throws AppException {
		try {
			return getPaymentManager().getPayment(room.getStayingDate(), room.getRoomNumber());
		}
		catch (PaymentException e) {
			throw wrap("Failed to load payment", e, e.getDetailMessages());
		}
	}

	private Room getOccupiedRoom(String roomNumber) throws RoomException {
		Room room = getRoomManager().getRoom(roomNumber);
		if (room == null) {
			RoomException exception = new RoomException(RoomException.CODE_ROOM_NOT_FOUND);
			exception.getDetailMessages().add("room_number[" + roomNumber + "]");
			throw exception;
		}
		if (room.getStayingDate() == null) {
			RoomException exception = new RoomException(RoomException.CODE_ROOM_NOT_FULL);
			exception.getDetailMessages().add("room_number[" + roomNumber + "]");
			throw exception;
		}
		return room;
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

	private PaymentManager getPaymentManager() {
		return ManagerFactory.getInstance().getPaymentManager();
	}
}
