/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.payment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import domain.Db;

/**
 * DB SQL implementation of Payment Data Object interface<br>
 *
 */
public class PaymentSqlDao implements PaymentDao {

	private static final String TABLE_NAME = "PAYMENT";

	/**
	 * @see domain.payment.PaymentDao#getPayment(java.lang.String)
	 */
	public Payment getPayment(String reservationNumber) throws PaymentException {
		Connection connection = null;
		PreparedStatement statement = null;
		ResultSet resultSet = null;
		try {
			connection = getConnection();
			statement = connection.prepareStatement("SELECT RESERVATIONNUMBER, AMOUNT, STATUS, METHOD FROM "
					+ TABLE_NAME + " WHERE RESERVATIONNUMBER = ?");
			statement.setString(1, reservationNumber);
			resultSet = statement.executeQuery();
			if (!resultSet.next()) {
				return null;
			}
			Payment payment = new Payment();
			payment.setReservationNumber(resultSet.getString("RESERVATIONNUMBER"));
			payment.setAmount(resultSet.getInt("AMOUNT"));
			payment.setStatus(resultSet.getString("STATUS"));
			payment.setMethod(PaymentMethod.fromCode(resultSet.getString("METHOD")));
			return payment;
		}
		catch (SQLException e) {
			PaymentException exception = new PaymentException(
					PaymentException.CODE_DB_EXEC_QUERY_ERROR, e);
			exception.getDetailMessages().add("getPayment()");
			throw exception;
		}
		finally {
			close(resultSet, statement, connection);
		}
	}

	/**
	 * @see domain.payment.PaymentDao#updatePayment(domain.payment.Payment)
	 */
	public void updatePayment(Payment payment) throws PaymentException {
		Connection connection = null;
		PreparedStatement statement = null;
		try {
			connection = getConnection();
			statement = connection.prepareStatement("UPDATE " + TABLE_NAME
					+ " SET AMOUNT = ?, STATUS = ?, METHOD = ? WHERE RESERVATIONNUMBER = ?");
			statement.setInt(1, payment.getAmount());
			statement.setString(2, payment.getStatus());
			statement.setString(3, payment.getMethod().getCode());
			statement.setString(4, payment.getReservationNumber());
			statement.executeUpdate();
		}
		catch (SQLException e) {
			PaymentException exception = new PaymentException(
					PaymentException.CODE_DB_EXEC_QUERY_ERROR, e);
			exception.getDetailMessages().add("updatePayment()");
			throw exception;
		}
		finally {
			close(null, statement, connection);
		}
	}

	/**
	 * @see domain.payment.PaymentDao#createPayment(domain.payment.Payment)
	 */
	public void createPayment(Payment payment) throws PaymentException {
		Connection connection = null;
		PreparedStatement statement = null;
		try {
			connection = getConnection();
			statement = connection.prepareStatement("INSERT INTO " + TABLE_NAME
					+ " (RESERVATIONNUMBER, AMOUNT, STATUS, METHOD) VALUES (?, ?, ?, ?)");
			statement.setString(1, payment.getReservationNumber());
			statement.setInt(2, payment.getAmount());
			statement.setString(3, payment.getStatus());
			statement.setString(4, payment.getMethod().getCode());
			statement.executeUpdate();
		}
		catch (SQLException e) {
			PaymentException exception = new PaymentException(
					PaymentException.CODE_DB_EXEC_QUERY_ERROR, e);
			exception.getDetailMessages().add("createPayment()");
			throw exception;
		}
		finally {
			close(null, statement, connection);
		}
	}

	private Connection getConnection() throws PaymentException {
		try {
			return Db.getConnection();
		}
		catch (SQLException e) {
			throw new PaymentException(PaymentException.CODE_DB_CONNECT_ERROR, e);
		}
	}

	private void close(ResultSet resultSet, PreparedStatement statement, Connection connection)
			throws PaymentException {
		try {
			if (resultSet != null) {
				resultSet.close();
			}
			if (statement != null) {
				statement.close();
			}
			if (connection != null) {
				connection.close();
			}
		}
		catch (SQLException e) {
			throw new PaymentException(PaymentException.CODE_DB_CLOSE_ERROR, e);
		}
	}
}
