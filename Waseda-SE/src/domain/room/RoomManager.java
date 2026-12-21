/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.room;

import java.util.Set;

import domain.DaoFactory;

/**
 * Manager for rooms<br>
 *
 */
public class RoomManager {

	/**
	 * Picks the lowest-numbered room that takes the guests and is not in blockedRoomNumbers.
	 *
	 * @param blockedRoomNumbers rooms already taken for the requested dates
	 */
	public Room findAvailableRoom(int guests, Set<String> blockedRoomNumbers) throws RoomException {
		for (Room room : getRoomDao().getRoomsWithCapacity(guests)) {
			if (!blockedRoomNumbers.contains(room.getRoomNumber())) {
				return room;
			}
		}
		RoomException exception = new RoomException(RoomException.CODE_EMPTYROOM_NOT_FOUND);
		exception.getDetailMessages().add("guests[" + guests + "]");
		throw exception;
	}

	public Room getRoom(String roomNumber) throws RoomException {
		Room room = getRoomDao().getRoom(roomNumber);
		if (room == null) {
			RoomException exception = new RoomException(RoomException.CODE_ROOM_NOT_FOUND);
			exception.getDetailMessages().add("room_number[" + roomNumber + "]");
			throw exception;
		}
		return room;
	}

	private RoomDao getRoomDao() {
		return DaoFactory.getInstance().getRoomDao();
	}
}
