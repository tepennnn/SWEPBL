/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.payment;

import domain.DaoFactory;

/**
 * Manager for payments<br>
 *
 */
public class PaymentManager {

	public void createPayment(String reservationNumber, int amount) throws PaymentException {
		Payment payment = new Payment();
		payment.setReservationNumber(reservationNumber);
		payment.setAmount(amount);
		payment.setStatus(Payment.STATUS_UNPAID);
		payment.setMethod(PaymentMethod.DEFAULT);
		getPaymentDao().createPayment(payment);
	}

	/**
	 * Marks the payment of the reservation as paid (unpaid -> paid only)
	 */
	public void confirmPayment(String reservationNumber) throws PaymentException {
		Payment payment = getUnpaidPayment(reservationNumber);
		payment.setStatus(Payment.STATUS_PAID);
		getPaymentDao().updatePayment(payment);
	}

	/**
	 * The guest wants to pay another way; possible until the payment is confirmed
	 */
	public void changeMethod(String reservationNumber, PaymentMethod method)
			throws PaymentException {
		Payment payment = getUnpaidPayment(reservationNumber);
		payment.setMethod(method);
		getPaymentDao().updatePayment(payment);
	}

	/**
	 * The customer pays without the front desk
	 */
	public void payOnline(String reservationNumber, PaymentMethod method) throws PaymentException {
		if (!method.isOnline()) {
			throw exception(PaymentException.CODE_METHOD_NOT_ONLINE, reservationNumber);
		}
		Payment payment = getUnpaidPayment(reservationNumber);
		payment.setMethod(method);
		payment.setStatus(Payment.STATUS_PAID);
		getPaymentDao().updatePayment(payment);
	}

	private Payment getUnpaidPayment(String reservationNumber) throws PaymentException {
		Payment payment = getPayment(reservationNumber);
		if (payment == null) {
			throw exception(PaymentException.CODE_PAYMENT_NOT_FOUND, reservationNumber);
		}
		if (payment.isPaid()) {
			throw exception(PaymentException.CODE_PAYMENT_ALREADY_PAID, reservationNumber);
		}
		return payment;
	}

	/**
	 * Throws unless the payment of the reservation has been confirmed
	 */
	public void requirePaid(String reservationNumber) throws PaymentException {
		Payment payment = getPayment(reservationNumber);
		if (payment == null || !payment.isPaid()) {
			throw exception(PaymentException.CODE_PAYMENT_NOT_CONFIRMED, reservationNumber);
		}
	}

	/**
	 * Payment of the reservation, or null before check-in
	 */
	public Payment getPayment(String reservationNumber) throws PaymentException {
		return getPaymentDao().getPayment(reservationNumber);
	}

	private static PaymentException exception(int code, String reservationNumber) {
		PaymentException exception = new PaymentException(code);
		exception.getDetailMessages().add("reservation_number[" + reservationNumber + "]");
		return exception;
	}

	private PaymentDao getPaymentDao() {
		return DaoFactory.getInstance().getPaymentDao();
	}
}
