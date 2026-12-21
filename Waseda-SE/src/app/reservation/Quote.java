package app.reservation;

import domain.room.Room;

/**
 * The room a stay would get and what it costs, before anything is booked
 */
public class Quote {

	private final Room room;

	private final int nights;

	Quote(Room room, int nights) {
		this.room = room;
		this.nights = nights;
	}

	public Room getRoom() {
		return room;
	}

	public int getNights() {
		return nights;
	}

	public int getTotalPrice() {
		return room.priceFor(nights);
	}
}
