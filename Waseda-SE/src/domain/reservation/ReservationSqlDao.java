/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.reservation;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import util.DateUtil;

/**
 * DB SQL implementation of Reservation Data Object interface<br>
 *
 */
public class ReservationSqlDao implements ReservationDao {

	private static final String ID = "sa";

	private static final String PASSWORD = "";

	private static final String DRIVER_NAME = "org.hsqldb.jdbcDriver";

	private static final String URL = "jdbc:hsqldb:hsql://localhost;shutdown=true";

	private static final String TABLE_NAME = "RESERVATION";

	private static final String COLUMNS = "reservationnumber, stayingdate, status, customerid";

	/**
	 * @see domain.reservation.ReservationDao#getReservation(java.lang.String)
	 */
	public Reservation getReservation(String reservationNumber) throws ReservationException {
		List result = query("SELECT " + COLUMNS + " FROM " + TABLE_NAME
				+ " WHERE reservationnumber = ?", reservationNumber, "getReservation()");
		return result.isEmpty() ? null : (Reservation) result.get(0);
	}

	/**
	 * @see domain.reservation.ReservationDao#getReservationsByCustomer(java.lang.String)
	 */
	public List getReservationsByCustomer(String customerId) throws ReservationException {
		return query("SELECT " + COLUMNS + " FROM " + TABLE_NAME
				+ " WHERE customerid = ? ORDER BY stayingdate", customerId,
				"getReservationsByCustomer()");
	}

	/**
	 * @see domain.reservation.ReservationDao#getReservationsByStatus(java.lang.String)
	 */
	public List getReservationsByStatus(String status) throws ReservationException {
		return query("SELECT " + COLUMNS + " FROM " + TABLE_NAME
				+ " WHERE status = ? ORDER BY stayingdate", status, "getReservationsByStatus()");
	}

	/**
	 * Updates status and staying date (the staying date changes when a customer edits a booking).
	 *
	 * @see domain.reservation.ReservationDao#updateReservation(domain.reservation.Reservation)
	 */
	public void updateReservation(Reservation reservation) throws ReservationException {
		Connection connection = null;
		PreparedStatement statement = null;
		try {
			connection = getConnection();
			statement = connection.prepareStatement("UPDATE " + TABLE_NAME
					+ " SET status = ?, stayingdate = ? WHERE reservationnumber = ?");
			statement.setString(1, reservation.getStatus());
			statement.setString(2, DateUtil.convertToString(reservation.getStayingDate()));
			statement.setString(3, reservation.getReservationNumber());
			statement.executeUpdate();
		}
		catch (SQLException e) {
			ReservationException exception = new ReservationException(
					ReservationException.CODE_DB_EXEC_QUERY_ERROR, e);
			exception.getDetailMessages().add("updateReservation()");
			throw exception;
		}
		finally {
			close(null, statement, connection);
		}
	}

	/**
	 * @see domain.reservation.ReservationDao#createReservation(domain.reservation.Reservation)
	 */
	public void createReservation(Reservation reservation) throws ReservationException {
		Connection connection = null;
		PreparedStatement statement = null;
		try {
			connection = getConnection();
			statement = connection.prepareStatement("INSERT INTO " + TABLE_NAME + " (" + COLUMNS
					+ ") VALUES (?, ?, ?, ?)");
			statement.setString(1, reservation.getReservationNumber());
			statement.setString(2, DateUtil.convertToString(reservation.getStayingDate()));
			statement.setString(3, reservation.getStatus());
			statement.setString(4, reservation.getCustomerId());
			statement.executeUpdate();
		}
		catch (SQLException e) {
			ReservationException exception = new ReservationException(
					ReservationException.CODE_DB_EXEC_QUERY_ERROR, e);
			exception.getDetailMessages().add("createReservation()");
			throw exception;
		}
		finally {
			close(null, statement, connection);
		}
	}

	private List query(String sql, String parameter, String caller) throws ReservationException {
		Connection connection = null;
		PreparedStatement statement = null;
		ResultSet resultSet = null;
		List reservations = new ArrayList();
		try {
			connection = getConnection();
			statement = connection.prepareStatement(sql);
			statement.setString(1, parameter);
			resultSet = statement.executeQuery();
			while (resultSet.next()) {
				Reservation reservation = new Reservation();
				reservation.setReservationNumber(resultSet.getString("reservationnumber"));
				reservation.setStayingDate(DateUtil.convertToDate(resultSet.getString("stayingdate")));
				reservation.setStatus(resultSet.getString("status"));
				reservation.setCustomerId(resultSet.getString("customerid"));
				reservations.add(reservation);
			}
		}
		catch (SQLException e) {
			ReservationException exception = new ReservationException(
					ReservationException.CODE_DB_EXEC_QUERY_ERROR, e);
			exception.getDetailMessages().add(caller);
			throw exception;
		}
		finally {
			close(resultSet, statement, connection);
		}
		return reservations;
	}

	private Connection getConnection() throws ReservationException {
		Connection connection = null;
		try {
			Class.forName(DRIVER_NAME);
			connection = DriverManager.getConnection(URL, ID, PASSWORD);
		}
		catch (Exception e) {
			throw new ReservationException(ReservationException.CODE_DB_CONNECT_ERROR, e);
		}
		return connection;
	}

	private void close(ResultSet resultSet, PreparedStatement statement, Connection connection)
			throws ReservationException {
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
			throw new ReservationException(ReservationException.CODE_DB_CLOSE_ERROR, e);
		}
	}
}
