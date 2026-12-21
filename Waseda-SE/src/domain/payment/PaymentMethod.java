package domain.payment;

/**
 * How a guest pays. The code is what the METHOD column stores.
 */
public enum PaymentMethod {

	CASH("cash", "Cash", false),

	CREDIT_CARD("credit_card", "Credit card", true),

	MOBILE("mobile", "Mobile payment", true);

	/** Method of a new bill, until somebody chooses another one */
	public static final PaymentMethod DEFAULT = CASH;

	private final String code;

	private final String label;

	private final boolean online;

	private PaymentMethod(String code, String label, boolean online) {
		this.code = code;
		this.label = label;
		this.online = online;
	}

	public String getCode() {
		return code;
	}

	public String getLabel() {
		return label;
	}

	/**
	 * Whether customers can pay this way by themselves, without the front desk
	 */
	public boolean isOnline() {
		return online;
	}

	/**
	 * Method with the code, or null if there is none
	 */
	public static PaymentMethod fromCode(String code) {
		for (PaymentMethod method : values()) {
			if (method.code.equals(code)) {
				return method;
			}
		}
		return null;
	}
}
