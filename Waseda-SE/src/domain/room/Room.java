/*
 * Copyright(C) 2007-2013 National Institute of Informatics, All rights reserved.
 */
package domain.room;

/**
 * Room entity (static inventory: whether it is free on a date comes from reservations)<br>
 *
 */
public class Room {

	private String roomNumber;

	private int capacity;

	/**
	 * Price per night in yen
	 */
	private int price;

	public String getRoomNumber() {
		return roomNumber;
	}

	public void setRoomNumber(String roomNumber) {
		this.roomNumber = roomNumber;
	}

	public int getCapacity() {
		return capacity;
	}

	public void setCapacity(int capacity) {
		this.capacity = capacity;
	}

	public int getPrice() {
		return price;
	}

	public void setPrice(int price) {
		this.price = price;
	}

	/**
	 * Total price of a stay of the given number of nights in this room
	 */
	public int priceFor(int nights) {
		return price * nights;
	}
}
