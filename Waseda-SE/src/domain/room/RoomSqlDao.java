/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.room;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import domain.Db;

/**
 * DB SQL implementation of Room Data Object interface<br>
 *
 */
public class RoomSqlDao implements RoomDao {

	private static final String SELECT = "SELECT ROOMNUMBER, CAPACITY, PRICE FROM ROOM";

	/**
	 * @see domain.room.RoomDao#getRoom(java.lang.String)
	 */
	public Room getRoom(String roomNumber) throws RoomException {
		Connection connection = null;
		PreparedStatement statement = null;
		ResultSet resultSet = null;
		try {
			connection = getConnection();
			statement = connection.prepareStatement(SELECT + " WHERE ROOMNUMBER = ?");
			statement.setString(1, roomNumber);
			resultSet = statement.executeQuery();
			return resultSet.next() ? toRoom(resultSet) : null;
		}
		catch (SQLException e) {
			RoomException exception = new RoomException(RoomException.CODE_DB_EXEC_QUERY_ERROR, e);
			exception.getDetailMessages().add("getRoom()");
			throw exception;
		}
		finally {
			close(resultSet, statement, connection);
		}
	}

	/**
	 * ROOMNUMBER is a VARCHAR, so it is cast to sort 2 before 10.
	 *
	 * @see domain.room.RoomDao#getRoomsWithCapacity(int)
	 */
	public List<Room> getRoomsWithCapacity(int minCapacity) throws RoomException {
		Connection connection = null;
		PreparedStatement statement = null;
		ResultSet resultSet = null;
		List<Room> rooms = new ArrayList<Room>();
		try {
			connection = getConnection();
			statement = connection.prepareStatement(SELECT
					+ " WHERE CAPACITY >= ? ORDER BY CAST(ROOMNUMBER AS INTEGER)");
			statement.setInt(1, minCapacity);
			resultSet = statement.executeQuery();
			while (resultSet.next()) {
				rooms.add(toRoom(resultSet));
			}
		}
		catch (SQLException e) {
			RoomException exception = new RoomException(RoomException.CODE_DB_EXEC_QUERY_ERROR, e);
			exception.getDetailMessages().add("getRoomsWithCapacity()");
			throw exception;
		}
		finally {
			close(resultSet, statement, connection);
		}
		return rooms;
	}

	private Room toRoom(ResultSet resultSet) throws SQLException {
		Room room = new Room();
		room.setRoomNumber(resultSet.getString("ROOMNUMBER"));
		room.setCapacity(resultSet.getInt("CAPACITY"));
		room.setPrice(resultSet.getInt("PRICE"));
		return room;
	}

	private Connection getConnection() throws RoomException {
		try {
			return Db.getConnection();
		}
		catch (SQLException e) {
			throw new RoomException(RoomException.CODE_DB_CONNECT_ERROR, e);
		}
	}

	private void close(ResultSet resultSet, PreparedStatement statement, Connection connection)
			throws RoomException {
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
			throw new RoomException(RoomException.CODE_DB_CLOSE_ERROR, e);
		}
	}
}
