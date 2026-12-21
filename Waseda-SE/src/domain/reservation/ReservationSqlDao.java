/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.reservation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import util.DateUtil;
import domain.Db;

/**
 * DB SQL implementation of Reservation Data Object interface<br>
 * Dates are stored as yyyy/MM/dd strings, so comparing the strings compares the dates.
 */
public class ReservationSqlDao implements ReservationDao {

	private static final String TABLE_NAME = "RESERVATION";

	private static final String COLUMNS = "RESERVATIONNUMBER, CUSTOMERID, ROOMNUMBER, CHECKINDATE, CHECKOUTDATE, GUESTS, STATUS";

	private static final String SELECT = "SELECT " + COLUMNS + " FROM " + TABLE_NAME;

	private static final String ORDER = " ORDER BY CHECKINDATE, RESERVATIONNUMBER";

	/**
	 * @see domain.reservation.ReservationDao#getReservation(java.lang.String)
	 */
	public Reservation getReservation(String reservationNumber) throws ReservationException {
		List<Reservation> result = query(SELECT + " WHERE RESERVATIONNUMBER = ?",
				"getReservation()", reservationNumber);
		return result.isEmpty() ? null : result.get(0);
	}

	/**
	 * @see domain.reservation.ReservationDao#getReservationsByCustomer(java.lang.String)
	 */
	public List<Reservation> getReservationsByCustomer(String customerId)
			throws ReservationException {
		return query(SELECT + " WHERE CUSTOMERID = ?" + ORDER, "getReservationsByCustomer()",
				customerId);
	}

	/**
	 * @see domain.reservation.ReservationDao#getReservationsByStatus(domain.reservation.ReservationStatus)
	 */
	public List<Reservation> getReservationsByStatus(ReservationStatus status)
			throws ReservationException {
		return query(SELECT + " WHERE STATUS = ?" + ORDER, "getReservationsByStatus()",
				status.getCode());
	}

	/**
	 * @see domain.reservation.ReservationDao#getReservationsByRoom(java.lang.String,
	 *      domain.reservation.ReservationStatus)
	 */
	public List<Reservation> getReservationsByRoom(String roomNumber, ReservationStatus status)
			throws ReservationException {
		return query(SELECT + " WHERE ROOMNUMBER = ? AND STATUS = ?" + ORDER,
				"getReservationsByRoom()", roomNumber, status.getCode());
	}

	/**
	 * Two stays overlap when each one starts before the other ends; a stay that checks out on the
	 * day another checks in does not overlap it.
	 *
	 * @see domain.reservation.ReservationDao#getReservationsOverlapping(java.util.Date,
	 *      java.util.Date)
	 */
	public List<Reservation> getReservationsOverlapping(Date checkIn, Date checkOut)
			throws ReservationException {
		return query(SELECT + " WHERE CHECKINDATE < ? AND CHECKOUTDATE > ?",
				"getReservationsOverlapping()", DateUtil.convertToString(checkOut),
				DateUtil.convertToString(checkIn));
	}

	/**
	 * @see domain.reservation.ReservationDao#updateReservation(domain.reservation.Reservation)
	 */
	public void updateReservation(Reservation reservation) throws ReservationException {
		Connection connection = null;
		PreparedStatement statement = null;
		try {
			connection = getConnection();
			statement = connection.prepareStatement("UPDATE " + TABLE_NAME
					+ " SET ROOMNUMBER = ?, CHECKINDATE = ?, CHECKOUTDATE = ?, GUESTS = ?, STATUS = ?"
					+ " WHERE RESERVATIONNUMBER = ?");
			statement.setString(1, reservation.getRoomNumber());
			statement.setString(2, DateUtil.convertToString(reservation.getCheckInDate()));
			statement.setString(3, DateUtil.convertToString(reservation.getCheckOutDate()));
			statement.setInt(4, reservation.getGuests());
			statement.setString(5, reservation.getStatus().getCode());
			statement.setString(6, reservation.getReservationNumber());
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
					+ ") VALUES (?, ?, ?, ?, ?, ?, ?)");
			statement.setString(1, reservation.getReservationNumber());
			statement.setString(2, reservation.getCustomerId());
			statement.setString(3, reservation.getRoomNumber());
			statement.setString(4, DateUtil.convertToString(reservation.getCheckInDate()));
			statement.setString(5, DateUtil.convertToString(reservation.getCheckOutDate()));
			statement.setInt(6, reservation.getGuests());
			statement.setString(7, reservation.getStatus().getCode());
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

	private List<Reservation> query(String sql, String caller, String... parameters)
			throws ReservationException {
		Connection connection = null;
		PreparedStatement statement = null;
		ResultSet resultSet = null;
		List<Reservation> reservations = new ArrayList<Reservation>();
		try {
			connection = getConnection();
			statement = connection.prepareStatement(sql);
			for (int i = 0; i < parameters.length; i++) {
				statement.setString(i + 1, parameters[i]);
			}
			resultSet = statement.executeQuery();
			while (resultSet.next()) {
				Reservation reservation = new Reservation();
				reservation.setReservationNumber(resultSet.getString("RESERVATIONNUMBER"));
				reservation.setCustomerId(resultSet.getString("CUSTOMERID"));
				reservation.setRoomNumber(resultSet.getString("ROOMNUMBER"));
				reservation.setCheckInDate(DateUtil.convertToDate(resultSet.getString("CHECKINDATE")));
				reservation.setCheckOutDate(DateUtil.convertToDate(resultSet.getString("CHECKOUTDATE")));
				reservation.setGuests(resultSet.getInt("GUESTS"));
				reservation.setStatus(ReservationStatus.fromCode(resultSet.getString("STATUS")));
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
		try {
			return Db.getConnection();
		}
		catch (SQLException e) {
			throw new ReservationException(ReservationException.CODE_DB_CONNECT_ERROR, e);
		}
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
