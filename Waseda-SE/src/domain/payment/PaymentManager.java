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
		getPaymentDao().createPayment(payment);
	}

	/**
	 * Marks the payment of the reservation as paid (unpaid -> paid only)
	 */
	public void confirmPayment(String reservationNumber) throws PaymentException {
		PaymentDao paymentDao = getPaymentDao();
		Payment payment = paymentDao.getPayment(reservationNumber);
		if (payment == null) {
			PaymentException exception = new PaymentException(
					PaymentException.CODE_PAYMENT_NOT_FOUND);
			exception.getDetailMessages().add("reservation_number[" + reservationNumber + "]");
			throw exception;
		}
		if (payment.isPaid()) {
			PaymentException exception = new PaymentException(
					PaymentException.CODE_PAYMENT_ALREADY_PAID);
			exception.getDetailMessages().add("reservation_number[" + reservationNumber + "]");
			throw exception;
		}
		payment.setStatus(Payment.STATUS_PAID);
		paymentDao.updatePayment(payment);
	}

	/**
	 * Throws unless the payment of the reservation has been confirmed
	 */
	public void requirePaid(String reservationNumber) throws PaymentException {
		Payment payment = getPayment(reservationNumber);
		if (payment == null || !payment.isPaid()) {
			PaymentException exception = new PaymentException(
					PaymentException.CODE_PAYMENT_NOT_CONFIRMED);
			exception.getDetailMessages().add("reservation_number[" + reservationNumber + "]");
			throw exception;
		}
	}

	/**
	 * Payment of the reservation, or null before check-in
	 */
	public Payment getPayment(String reservationNumber) throws PaymentException {
		return getPaymentDao().getPayment(reservationNumber);
	}

	private PaymentDao getPaymentDao() {
		return DaoFactory.getInstance().getPaymentDao();
	}
}
