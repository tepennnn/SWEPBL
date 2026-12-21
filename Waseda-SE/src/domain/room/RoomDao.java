/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.room;

import java.util.List;

/**
 * Interface for accessing to Room Data Object<br>
 *
 */
public interface RoomDao {

	public Room getRoom(String roomNumber) throws RoomException;

	/**
	 * Rooms that take at least minCapacity guests, lowest room number first
	 */
	public List<Room> getRoomsWithCapacity(int minCapacity) throws RoomException;
}
