/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.payment;

import java.util.ArrayList;
import java.util.List;

/**
 * Exception specific to payment
 *
 */
public class PaymentException extends Exception {

	private List detailMessages = new ArrayList();

	public static final int CODE_PAYMENT_NOT_FOUND = 1;

	public static final int CODE_PAYMENT_ALREADY_PAID = 2;

	public static final int CODE_DB_EXEC_QUERY_ERROR = 3;

	public static final int CODE_DB_CONNECT_ERROR = 4;

	public static final int CODE_DB_CLOSE_ERROR = 5;

	public static final int CODE_PAYMENT_NOT_CONFIRMED = 6;

	public static final int CODE_METHOD_NOT_ONLINE = 7;

	private static final String MESSAGE_PAYMENT_NOT_FOUND = "No applicable payment data was found.";

	private static final String MESSAGE_PAYMENT_ALREADY_PAID = "The payment has already been confirmed.";

	private static final String MESSAGE_DB_EXEC_QUERY_ERROR = "An error occurred while executing the query.";

	private static final String MESSAGE_DB_CONNECT_ERROR = "The system could not connect to the database.";

	private static final String MESSAGE_DB_CLOSE_ERROR = "The system could not disconnect from the database.";

	private static final String MESSAGE_PAYMENT_NOT_CONFIRMED = "Confirm the payment before checking out";

	private static final String MESSAGE_METHOD_NOT_ONLINE = "This payment method is only possible at the front desk";

	private int code;

	public PaymentException(int code) {
		super();
		this.code = code;
	}

	public PaymentException(int code, Throwable cause) {
		super(cause);
		this.code = code;
	}

	public int getCode() {
		return code;
	}

	public String getMessage() {
		String result = null;
		switch (code) {
			case CODE_PAYMENT_NOT_FOUND:
				result = MESSAGE_PAYMENT_NOT_FOUND;
				break;
			case CODE_PAYMENT_ALREADY_PAID:
				result = MESSAGE_PAYMENT_ALREADY_PAID;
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
			case CODE_PAYMENT_NOT_CONFIRMED:
				result = MESSAGE_PAYMENT_NOT_CONFIRMED;
				break;
			case CODE_METHOD_NOT_ONLINE:
				result = MESSAGE_METHOD_NOT_ONLINE;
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
