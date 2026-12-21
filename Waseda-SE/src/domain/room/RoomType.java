package domain.room;

/**
 * Room tiers of the hotel: capacity, room number range and price per night.<br>
 * DbSchema inserts one ROOM row per room number from this table.
 */
public enum RoomType {

	SINGLE(1, 1, 333, 8000),

	DOUBLE(2, 334, 666, 12000),

	FAMILY(4, 667, 999, 20000);

	private final int capacity;

	private final int firstRoomNumber;

	private final int lastRoomNumber;

	private final int pricePerNight;

	private RoomType(int capacity, int firstRoomNumber, int lastRoomNumber, int pricePerNight) {
		this.capacity = capacity;
		this.firstRoomNumber = firstRoomNumber;
		this.lastRoomNumber = lastRoomNumber;
		this.pricePerNight = pricePerNight;
	}

	public int getCapacity() {
		return capacity;
	}

	public int getFirstRoomNumber() {
		return firstRoomNumber;
	}

	public int getLastRoomNumber() {
		return lastRoomNumber;
	}

	public int getPricePerNight() {
		return pricePerNight;
	}

	/**
	 * Largest number of guests any room can take
	 */
	public static int maxCapacity() {
		int max = 0;
		for (RoomType type : values()) {
			max = Math.max(max, type.capacity);
		}
		return max;
	}
}
