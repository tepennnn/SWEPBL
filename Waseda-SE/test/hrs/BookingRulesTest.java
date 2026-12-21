package hrs;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Date;
import java.util.List;

import util.DateUtil;
import app.AppException;
import app.checkin.CheckInRoomControl;
import app.checkout.CheckOutRoomControl;
import app.cui.CUI;
import app.login.LoginControl;
import app.reservation.Quote;
import app.reservation.ReserveRoomControl;
import domain.Db;
import domain.DbSchema;
import domain.payment.PaymentMethod;
import domain.reservation.Reservation;
import domain.user.User;

/**
 * Tests of the booking rules, listed in TEST_CASES.md. Run main from the Waseda-SE folder.<br>
 * Every test starts with an empty database. Dates count from today, so the tests do not expire.
 */
public class BookingRulesTest {

	private static final String NOT_ALLOWED = "Not possible in the reservation's current status";

	private static final String NOT_OWNED = "Reservation belongs to another customer";

	private interface Action {
		void run() throws Exception;
	}

	private final ReserveRoomControl reserve = new ReserveRoomControl();

	private final CheckInRoomControl checkIn = new CheckInRoomControl();

	private final CheckOutRoomControl checkOut = new CheckOutRoomControl();

	private final LoginControl login = new LoginControl();

	private int passed;

	private int failed;

	public static void main(String[] args) {
		BookingRulesTest tests = new BookingRulesTest();
		tests.rooms();
		tests.stays();
		tests.changes();
		tests.checkInAndOut();
		tests.paymentMethods();
		tests.accounts();
		tests.textUi();
		System.out.println();
		System.out.println(tests.passed + " passed, " + tests.failed + " failed");
		System.exit(tests.failed == 0 ? 0 : 1);
	}

	// ------------------------------------------------------------------- rooms

	private void rooms() {
		test("B01 999 rooms in three groups with their prices", () -> {
			equal("333 rooms, 1 to 333, 8000 yen", roomGroup(1));
			equal("333 rooms, 334 to 666, 12000 yen", roomGroup(2));
			equal("333 rooms, 667 to 999, 20000 yen", roomGroup(4));
		});
		test("B02 starting the app again adds no rooms", () -> {
			DbSchema.ensure();
			equal("333 rooms, 1 to 333, 8000 yen", roomGroup(1));
		});
		test("B03 1 guest gets room 1, the next one room 2", () -> {
			equal("1", book("alice", 1, 3, 1).getRoomNumber());
			equal("2", book("bob", 1, 3, 1).getRoomNumber());
		});
		test("B04 2 guests get room 334, 3 and 4 guests get 667 and 668", () -> {
			equal("334", book("alice", 1, 3, 2).getRoomNumber());
			equal("667", book("alice", 1, 3, 3).getRoomNumber());
			equal("668", book("alice", 1, 3, 4).getRoomNumber());
		});
		test("B05 rooms are given out in number order (9, then 10)", () -> {
			for (int room = 1; room <= 11; room++) {
				equal(String.valueOf(room), book("alice", 1, 3, 1).getRoomNumber());
			}
		});
		test("B06 a room can be booked from the day another guest leaves", () -> {
			book("alice", 5, 8, 1);
			equal("1", book("bob", 8, 10, 1).getRoomNumber());
			equal("1", book("bob", 3, 5, 1).getRoomNumber());
		});
		test("B07 a room is taken if even one night overlaps", () -> {
			book("alice", 5, 8, 1);
			equal("2", book("bob", 7, 9, 1).getRoomNumber());
			equal("2", book("bob", 4, 6, 1).getRoomNumber());
			equal("3", book("bob", 1, 20, 1).getRoomNumber());
		});
		test("B08 when all 1-guest rooms are taken, 1 guest gets a 2-guest room", () -> {
			for (int i = 0; i < 333; i++) {
				book("alice", 1, 2, 1);
			}
			equal("334", book("bob", 1, 2, 1).getRoomNumber());
		});
		test("B09 when all 4-guest rooms are taken, 3 guests are refused", () -> {
			for (int i = 0; i < 333; i++) {
				book("alice", 1, 2, 4);
			}
			refused("No available rooms", () -> book("bob", 1, 2, 3));
			equal("334", book("bob", 1, 2, 2).getRoomNumber());
			equal("667", book("bob", 2, 3, 3).getRoomNumber());
		});
	}

	// ------------------------------------------------------------------- stays

	private void stays() {
		test("B10 the price is nights x price per night", () -> {
			Quote quote = reserve.quote(day(1), day(4), 2);
			equal(3, quote.getNights());
			equal(36000, quote.getTotalPrice());
		});
		test("B11 nights are counted across months and leap days", () -> {
			equal(3, DateUtil.daysBetween(DateUtil.convertToDate("2028/02/28"), DateUtil
					.convertToDate("2028/03/02")));
			equal(2, DateUtil.daysBetween(DateUtil.convertToDate("2026/12/31"), DateUtil
					.convertToDate("2027/01/02")));
		});
		test("B12 looking up a price books nothing", () -> {
			reserve.quote(day(1), day(4), 1);
			equal("1", reserve.quote(day(1), day(4), 1).getRoom().getRoomNumber());
			equal(0, checkIn.getPendingReservations().size());
		});
		test("B13 check-out on or before the check-in day is refused", () -> {
			String message = "The check-out date must be after the check-in date";
			refused(message, () -> book("alice", 3, 3, 1));
			refused(message, () -> book("alice", 3, 2, 1));
		});
		test("B14 check-in today is fine, yesterday is refused", () -> {
			book("alice", 0, 1, 1);
			refused("The check-in date cannot be in the past", () -> book("alice", -1, 1, 1));
		});
		test("B15 0 guests and 5 guests are refused", () -> {
			refused("The number of guests must be from 1 to 4", () -> book("alice", 1, 2, 0));
			refused("The number of guests must be from 1 to 4", () -> book("alice", 1, 2, 5));
		});
	}

	// ------------------------------------------------- customer changes and cancels

	private void changes() {
		test("B16 a longer stay keeps its own room", () -> {
			String number = book("alice", 1, 3, 1).getReservationNumber();
			equal("1", reserve.changeReservation(number, "alice", day(1), day(5), 1).getRoomNumber());
			equal(4, only("alice").nights());
		});
		test("B17 a change into somebody else's nights moves to the next free room", () -> {
			String number = book("alice", 1, 3, 1).getReservationNumber();
			book("bob", 3, 5, 1);
			equal("2", reserve.changeReservation(number, "alice", day(1), day(4), 1).getRoomNumber());
		});
		test("B18 more guests move the booking to a bigger room", () -> {
			String number = book("alice", 1, 3, 1).getReservationNumber();
			reserve.changeReservation(number, "alice", day(1), day(3), 4);
			equal("667", only("alice").getRoomNumber());
			equal(4, only("alice").getGuests());
		});
		test("B19 a refused change leaves the booking as it was", () -> {
			String number = book("alice", 1, 3, 1).getReservationNumber();
			refused("The check-out date must be after the check-in date", () -> reserve
					.changeReservation(number, "alice", day(3), day(1), 1));
			equal(day(1), only("alice").getCheckInDate());
			equal(day(3), only("alice").getCheckOutDate());
		});
		test("B20 cancelling frees the room", () -> {
			String number = book("alice", 1, 3, 1).getReservationNumber();
			reserve.cancelReservation(number, "alice");
			equal("Cancelled", only("alice").getStatus().getLabel());
			equal("1", book("bob", 1, 3, 1).getRoomNumber());
		});
		test("B21 customers see only their own bookings", () -> {
			book("alice", 1, 3, 1);
			equal(0, reserve.getCustomerReservations("bob").size());
			equal(1, reserve.getCustomerReservations("alice").size());
		});
		test("B22 customers cannot change, cancel or check out somebody else's booking", () -> {
			String number = book("alice", 1, 3, 1).getReservationNumber();
			refused(NOT_OWNED, () -> reserve.changeReservation(number, "bob", day(1), day(2), 1));
			refused(NOT_OWNED, () -> reserve.cancelReservation(number, "bob"));
			checkIn.checkIn(number);
			refused(NOT_OWNED, () -> checkOut.customerCheckOut(number, "bob",
					PaymentMethod.CREDIT_CARD));
			equal("Checked in", only("alice").getStatus().getLabel());
		});
	}

	// ------------------------------------------------------------------- staff

	private void checkInAndOut() {
		test("B23 check-in creates an unpaid bill for the whole stay", () -> {
			String number = book("alice", 1, 4, 2).getReservationNumber();
			equal(null, checkOut.getPayment(number));
			equal("334", checkIn.checkIn(number));
			equal(36000, checkOut.getPayment(number).getAmount());
			equal(false, checkOut.getPayment(number).isPaid());
		});
		test("B24 denying a check-in frees the room", () -> {
			String number = book("alice", 1, 3, 1).getReservationNumber();
			checkIn.denyCheckIn(number);
			equal("Denied", only("alice").getStatus().getLabel());
			equal("1", book("bob", 1, 3, 1).getRoomNumber());
		});
		test("B25 staff cannot check out a guest who has not paid", () -> {
			String number = checkedIn("alice");
			String message = "Confirm the payment before checking out";
			refused(message, () -> checkOut.checkOut("1"));
			refused(message, () -> checkOut.checkOutReservation(number));
			equal("Checked in", only("alice").getStatus().getLabel());
			equal(false, checkOut.getPayment(number).isPaid());
		});
		test("B26 after payment, staff can check out and the room is free", () -> {
			checkOut.confirmPayment(checkedIn("alice"));
			equal("2", book("bob", 1, 3, 1).getRoomNumber());
			checkOut.checkOut("1");
			equal("Checked out", only("alice").getStatus().getLabel());
			equal("1", book("carol", 1, 3, 1).getRoomNumber());
		});
		test("B27 a payment cannot be confirmed twice", () -> {
			String number = checkedIn("alice");
			checkOut.confirmPayment(number);
			refused("The payment has already been confirmed.", () -> checkOut.confirmPayment(number));
		});
		test("B28 a customer who checks out pays at the same time", () -> {
			String number = checkedIn("alice");
			checkOut.customerCheckOut(number, "alice",
					PaymentMethod.CREDIT_CARD);
			equal(true, checkOut.getPayment(number).isPaid());
			equal("Checked out", only("alice").getStatus().getLabel());
		});
		test("B29 a room nobody is checked in to cannot be checked out", () -> {
			book("alice", 1, 3, 1);
			refused("Reservation not found", () -> checkOut.checkOut("1"));
		});
		test("B30 a checked-in stay cannot be checked in again, denied, changed or cancelled", () -> {
			String number = checkedIn("alice");
			refused(NOT_ALLOWED, () -> checkIn.checkIn(number));
			refused(NOT_ALLOWED, () -> checkIn.denyCheckIn(number));
			refused(NOT_ALLOWED, () -> reserve.changeReservation(number, "alice", day(1), day(2), 1));
			refused(NOT_ALLOWED, () -> reserve.cancelReservation(number, "alice"));
		});
		test("B31 a booking that is not checked in cannot be checked out", () -> {
			String number = book("alice", 1, 3, 1).getReservationNumber();
			refused(NOT_ALLOWED, () -> checkOut.customerCheckOut(number, "alice",
					PaymentMethod.CREDIT_CARD));
			refused(NOT_ALLOWED, () -> checkOut.checkOutReservation(number));
		});
		test("B32 cancelled and finished bookings stay closed", () -> {
			String cancelled = book("alice", 1, 3, 1).getReservationNumber();
			reserve.cancelReservation(cancelled, "alice");
			refused(NOT_ALLOWED, () -> checkIn.checkIn(cancelled));
			String finished = checkedIn("bob");
			checkOut.customerCheckOut(finished, "bob",
					PaymentMethod.CREDIT_CARD);
			refused(NOT_ALLOWED, () -> checkIn.checkIn(finished));
			refused(NOT_ALLOWED, () -> reserve.cancelReservation(finished, "bob"));
		});
	}

	// --------------------------------------------------------- payment methods

	private void paymentMethods() {
		test("B40 a new bill is cash, and staff can change it until it is paid", () -> {
			String number = checkedIn("alice");
			equal(PaymentMethod.CASH, checkOut.getPayment(number).getMethod());
			checkOut.changePaymentMethod(number, PaymentMethod.MOBILE);
			equal(PaymentMethod.MOBILE, checkOut.getPayment(number).getMethod());
			equal(false, checkOut.getPayment(number).isPaid());
			equal(16000, checkOut.getPayment(number).getAmount());
			checkOut.confirmPayment(number);
			equal(PaymentMethod.MOBILE, checkOut.getPayment(number).getMethod());
			refused("The payment has already been confirmed.", () -> checkOut.changePaymentMethod(
					number, PaymentMethod.CASH));
		});
		test("B41 a customer cannot pay cash without the front desk", () -> {
			String number = checkedIn("alice");
			refused("This payment method is only possible at the front desk", () -> checkOut
					.customerCheckOut(number, "alice", PaymentMethod.CASH));
			equal("Checked in", only("alice").getStatus().getLabel());
			equal(false, checkOut.getPayment(number).isPaid());
		});
		test("B42 a customer who paid at the desk checks out without paying again", () -> {
			String number = checkedIn("alice");
			checkOut.confirmPayment(number);
			checkOut.customerCheckOut(number, "alice", PaymentMethod.CREDIT_CARD);
			equal(PaymentMethod.CASH, checkOut.getPayment(number).getMethod());
			equal("Checked out", only("alice").getStatus().getLabel());
		});
		test("B43 a database from before payment methods keeps its bills", () -> {
			String number = checkedIn("alice");
			Connection connection = Db.getConnection();
			Statement statement = connection.createStatement();
			statement.execute("ALTER TABLE PAYMENT DROP COLUMN METHOD");
			connection.close();
			DbSchema.ensure();
			equal(16000, checkOut.getPayment(number).getAmount());
			equal(PaymentMethod.CASH, checkOut.getPayment(number).getMethod());
		});
	}

	// ---------------------------------------------------------------- accounts

	private void accounts() {
		test("B33 a new customer can log in", () -> {
			login.registerCustomer("alice", "pw12", "Alice");
			equal("Alice", login.login(User.ROLE_CUSTOMER, "alice", "pw12").getName());
		});
		test("B34 a wrong password or unknown user gets the same refusal", () -> {
			String message = "Incorrect username or password";
			refused(message, () -> login.login(User.ROLE_CUSTOMER, "guest", "wrong"));
			refused(message, () -> login.login(User.ROLE_CUSTOMER, "nobody", "guest123"));
			refused(message, () -> login.login(User.ROLE_CUSTOMER, "' OR '1'='1", "x"));
		});
		test("B35 customer and staff logins are separate", () -> {
			login.login(User.ROLE_STAFF, "staff", "staff123");
			refused("Incorrect username or password", () -> login.login(User.ROLE_STAFF, "guest",
					"guest123"));
			refused("Incorrect username or password", () -> login.login(User.ROLE_CUSTOMER, "staff",
					"staff123"));
		});
		test("B36 a taken username is refused", () -> refused("Username is already taken",
				() -> login.registerCustomer("guest", "pw12", "Somebody")));
		test("B37 blank usernames and passwords under 4 characters are refused", () -> {
			refused("Enter a username of up to 50 characters", () -> login.registerCustomer("  ",
					"pw12", "A"));
			refused("Use a password of at least 4 characters", () -> login.registerCustomer("alice",
					"abc", "A"));
			login.registerCustomer("alice", "abcd", "A");
		});
	}

	// ----------------------------------------------------------------- text UI

	private void textUi() {
		test("B44 text UI: 'm' changes the payment method and goes on with check-out", () -> {
			String number = checkedIn("alice");
			String output = typeIntoTextUi("3\n1\nm\n2\ny\n9\n");
			contains("Payment method is Cash.", output);
			contains("Payment method is Credit card.", output);
			contains("Check-out has been completed.", output);
			equal(PaymentMethod.CREDIT_CARD, checkOut.getPayment(number).getMethod());
		});
		test("B38 text UI: check-out shows the fee, and 'n' keeps the guest checked in", () -> {
			checkedIn("alice");
			String output = typeIntoTextUi("3\n1\nn\n9\n");
			contains("Fee is 16000 yen. Payment method is Cash.", output);
			contains("The room stays occupied.", output);
			equal("Checked in", only("alice").getStatus().getLabel());
		});
		test("B39 text UI: 'y' confirms the payment and checks out", () -> {
			checkedIn("alice");
			contains("Check-out has been completed.", typeIntoTextUi("3\n1\ny\n9\n"));
			equal("Checked out", only("alice").getStatus().getLabel());
		});
	}

	private static String typeIntoTextUi(String input) throws Exception {
		InputStream in = System.in;
		PrintStream out = System.out;
		ByteArrayOutputStream output = new ByteArrayOutputStream();
		System.setIn(new ByteArrayInputStream(input.getBytes()));
		System.setOut(new PrintStream(output, true));
		try {
			CUI.main(new String[0]);
		}
		finally {
			System.setIn(in);
			System.setOut(out);
		}
		return output.toString();
	}

	// ----------------------------------------------------------------- helpers

	private static Date day(int daysFromToday) {
		return DateUtil.addDays(DateUtil.today(), daysFromToday);
	}

	private Reservation book(String customer, int from, int to, int guests) throws AppException {
		return reserve.makeReservation(customer, day(from), day(to), guests);
	}

	/**
	 * Checks the customer in for 2 nights and returns the reservation number
	 */
	private String checkedIn(String customer) throws AppException {
		String number = book(customer, 1, 3, 1).getReservationNumber();
		checkIn.checkIn(number);
		return number;
	}

	/**
	 * The customer's only reservation, read back from the database
	 */
	private Reservation only(String customer) throws AppException {
		List<Reservation> reservations = reserve.getCustomerReservations(customer);
		equal(1, reservations.size());
		return reservations.get(0);
	}

	private static String roomGroup(int capacity) throws Exception {
		Connection connection = Db.getConnection();
		try {
			ResultSet result = connection.createStatement().executeQuery(
					"SELECT COUNT(*), MIN(CAST(ROOMNUMBER AS INTEGER)), MAX(CAST(ROOMNUMBER AS INTEGER)),"
							+ " MIN(PRICE), MAX(PRICE) FROM ROOM WHERE CAPACITY = " + capacity);
			result.next();
			equal(result.getInt(4), result.getInt(5));
			return result.getInt(1) + " rooms, " + result.getInt(2) + " to " + result.getInt(3)
					+ ", " + result.getInt(4) + " yen";
		}
		finally {
			connection.close();
		}
	}

	private void test(String name, Action action) {
		try {
			TestDatabase.reset();
			action.run();
			passed++;
			System.out.println("PASS " + name);
		}
		catch (Throwable e) {
			failed++;
			System.out.println("FAIL " + name);
			System.out.println("     " + e);
		}
	}

	private static void equal(Object expected, Object actual) {
		if (expected == null ? actual != null : !expected.equals(actual)) {
			throw new AssertionError("expected " + expected + " but got " + actual);
		}
	}

	private static void contains(String expected, String text) {
		if (!text.contains(expected)) {
			throw new AssertionError("expected \"" + expected + "\" in: " + text);
		}
	}

	private static void refused(String expectedMessage, Action action) throws Exception {
		try {
			action.run();
		}
		catch (AppException e) {
			equal(expectedMessage, e.getDetailMessages().get(0));
			return;
		}
		throw new AssertionError("expected to be refused: " + expectedMessage);
	}
}
