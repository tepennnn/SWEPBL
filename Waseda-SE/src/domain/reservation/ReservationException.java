/*
 * Copyright(C) 2007 National Institute of Informatics, All rights reserved.
 */
package domain.reservation;

import java.util.ArrayList;
import java.util.List;

import domain.room.RoomType;

/**
 * Exception specific to reservation
 *
 */
public class ReservationException extends Exception {

	private List detailMessages = new ArrayList();

	public static final int CODE_RESERVATION_NOT_FOUND = 1;

	public static final int CODE_STATUS_NOT_ALLOWED = 2;

	public static final int CODE_DB_EXEC_QUERY_ERROR = 3;

	public static final int CODE_DB_CONNECT_ERROR = 4;

	public static final int CODE_DB_CLOSE_ERROR = 5;

	public static final int CODE_INVALID_STAY_DATES = 6;

	public static final int CODE_RESERVATION_NOT_OWNED = 7;

	public static final int CODE_INVALID_GUESTS = 8;

	public static final int CODE_CHECK_IN_DATE_PAST = 9;

	private static final String MESSAGE_RESERVATION_NOT_FOUND = "Reservation not found";

	private static final String MESSAGE_STATUS_NOT_ALLOWED = "Not possible in the reservation's current status";

	private static final String MESSAGE_DB_EXEC_QUERY_ERROR = "DB execution query error";

	private static final String MESSAGE_DB_CONNECT_ERROR = "DB connection error";

	private static final String MESSAGE_DB_CLOSE_ERROR = "DB close error";

	private static final String MESSAGE_INVALID_STAY_DATES = "The check-out date must be after the check-in date";

	private static final String MESSAGE_RESERVATION_NOT_OWNED = "Reservation belongs to another customer";

	private static final String MESSAGE_INVALID_GUESTS = "The number of guests must be from 1 to "
			+ RoomType.maxCapacity();

	private static final String MESSAGE_CHECK_IN_DATE_PAST = "The check-in date cannot be in the past";

	private int code;

	public ReservationException(int code) {
		super();
		this.code = code;
	}

	public ReservationException(int code, Throwable cause) {
		super(cause);
		this.code = code;
	}

	public int getCode() {
		return code;
	}

	public String getMessage() {
		String result = null;
		switch (code) {
			case CODE_RESERVATION_NOT_FOUND:
				result = MESSAGE_RESERVATION_NOT_FOUND;
				break;
			case CODE_STATUS_NOT_ALLOWED:
				result = MESSAGE_STATUS_NOT_ALLOWED;
				break;
			case CODE_DB_EXEC_QUERY_ERROR:
				result = MESSAGE_DB_EXEC_QUERY_ERROR;
				break;
			case CODE_DB_CONNECT_ERROR:
				result = MESSAGE_DB_CONNECT_ERROR;
				break;
			case CODE_DB_CLOSE_ERROR:
				result = MESSAGE_DB_CLOSE_ERROR;
				break;
			case CODE_INVALID_STAY_DATES:
				result = MESSAGE_INVALID_STAY_DATES;
				break;
			case CODE_RESERVATION_NOT_OWNED:
				result = MESSAGE_RESERVATION_NOT_OWNED;
				break;
			case CODE_INVALID_GUESTS:
				result = MESSAGE_INVALID_GUESTS;
				break;
			case CODE_CHECK_IN_DATE_PAST:
				result = MESSAGE_CHECK_IN_DATE_PAST;
				break;
			default:
				result = "";
				break;
		}
		return result;
	}

	public List getDetailMessages() {
		return detailMessages;
	}
}
