/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.payment;

/**
 * Payment entity: the bill for one reservation, created at check-in<br>
 *
 */
public class Payment {

	public static final String STATUS_UNPAID = "unpaid";

	public static final String STATUS_PAID = "paid";

	private String reservationNumber;

	/**
	 * Fee in yen for the whole stay
	 */
	private int amount;

	private String status;

	private PaymentMethod method;

	public String getReservationNumber() {
		return reservationNumber;
	}

	public void setReservationNumber(String reservationNumber) {
		this.reservationNumber = reservationNumber;
	}

	public int getAmount() {
		return amount;
	}

	public void setAmount(int amount) {
		this.amount = amount;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public PaymentMethod getMethod() {
		return method;
	}

	public void setMethod(PaymentMethod method) {
		this.method = method;
	}

	public boolean isPaid() {
		return STATUS_PAID.equals(status);
	}
}
