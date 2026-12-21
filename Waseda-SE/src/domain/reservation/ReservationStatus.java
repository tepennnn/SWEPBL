package domain.reservation;

/**
 * Life cycle of a reservation.<br>
 * BOOKED -> CHECKED_IN -> CHECKED_OUT, or BOOKED -> CANCELLED (by the customer) / DENIED (by
 * staff at check-in). The code is what the STATUS column stores.
 */
public enum ReservationStatus {

	BOOKED("booked", "Booked"),

	CHECKED_IN("checked_in", "Checked in"),

	CHECKED_OUT("checked_out", "Checked out"),

	CANCELLED("cancelled", "Cancelled"),

	DENIED("denied", "Denied");

	private final String code;

	private final String label;

	private ReservationStatus(String code, String label) {
		this.code = code;
		this.label = label;
	}

	public String getCode() {
		return code;
	}

	public String getLabel() {
		return label;
	}

	/**
	 * The only place that says which status changes are allowed
	 */
	public boolean canMoveTo(ReservationStatus next) {
		switch (this) {
			case BOOKED:
				return next == CHECKED_IN || next == CANCELLED || next == DENIED;
			case CHECKED_IN:
				return next == CHECKED_OUT;
			default:
				return false;
		}
	}

	/**
	 * Dates, guests and room can only be changed before check-in
	 */
	public boolean isEditable() {
		return this == BOOKED;
	}

	/**
	 * Whether a reservation in this status keeps its room taken for its dates
	 */
	public boolean blocksRoom() {
		return this == BOOKED || this == CHECKED_IN;
	}

	public static ReservationStatus fromCode(String code) {
		for (ReservationStatus status : values()) {
			if (status.code.equals(code)) {
				return status;
			}
		}
		throw new IllegalArgumentException("Unknown reservation status: " + code);
	}
}
