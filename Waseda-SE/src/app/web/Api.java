package app.web;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import util.DateUtil;
import app.AppException;
import app.checkin.CheckInRoomControl;
import app.checkout.CheckOutRoomControl;
import app.login.LoginControl;
import app.reservation.Quote;
import app.reservation.ReserveRoomControl;
import domain.payment.Payment;
import domain.payment.PaymentMethod;
import domain.reservation.Reservation;
import domain.reservation.ReservationStatus;
import domain.room.Room;
import domain.user.User;

/**
 * Boundary class for the browser: turns requests into calls of the Control classes.<br>
 * Every route states who may call it, and customer routes always use the logged-in username, so
 * a customer cannot reach staff actions or somebody else's reservations.
 */
class Api {

	private interface Action {
		Object run(Map<String, String> params, Session session) throws AppException, ApiException;
	}

	private static class Route {

		private final String role;

		private final Action action;

		Route(String role, Action action) {
			this.role = role;
			this.action = action;
		}
	}

	/**
	 * Who is logged in for one request. Setting the user makes WebServer start or end the session.
	 */
	static class Session {

		User user;

		Session(User user) {
			this.user = user;
		}
	}

	private final LoginControl loginControl = new LoginControl();

	private final ReserveRoomControl reserveRoomControl = new ReserveRoomControl();

	private final CheckInRoomControl checkInRoomControl = new CheckInRoomControl();

	private final CheckOutRoomControl checkOutRoomControl = new CheckOutRoomControl();

	private final Map<String, Route> routes = new HashMap<String, Route>();

	Api() {
		// Anyone (role == null)
		add("GET /api/session", null, (p, s) -> describe(s.user));
		add("POST /api/login", null, this::login);
		add("POST /api/register", null, this::register);
		add("POST /api/logout", null, (p, s) -> {
			s.user = null;
			return null;
		});

		add("GET /api/payment-methods", null, (p, s) -> paymentMethods());

		add("GET /api/reservations", User.ROLE_CUSTOMER, this::ownReservations);
		add("GET /api/quote", User.ROLE_CUSTOMER, this::quote);
		add("POST /api/reservations/book", User.ROLE_CUSTOMER, (p, s) -> describe(
				reserveRoomControl.makeReservation(s.user.getUsername(), date(p, "checkIn"),
						date(p, "checkOut"), guests(p))));
		add("POST /api/reservations/change", User.ROLE_CUSTOMER, (p, s) -> describe(
				reserveRoomControl.changeReservation(required(p, "number"), s.user.getUsername(),
						date(p, "checkIn"), date(p, "checkOut"), guests(p))));
		add("POST /api/reservations/cancel", User.ROLE_CUSTOMER, (p, s) -> {
			reserveRoomControl.cancelReservation(required(p, "number"), s.user.getUsername());
			return null;
		});
		add("POST /api/reservations/checkout", User.ROLE_CUSTOMER, (p, s) -> {
			checkOutRoomControl.customerCheckOut(required(p, "number"), s.user.getUsername(),
					paymentMethod(p));
			return null;
		});

		add("GET /api/desk/arrivals", User.ROLE_STAFF, (p, s) -> describeAll(
				checkInRoomControl.getPendingReservations()));
		add("GET /api/desk/guests", User.ROLE_STAFF, (p, s) -> describeAll(
				checkOutRoomControl.getCheckedInReservations()));
		add("POST /api/desk/checkin", User.ROLE_STAFF, (p, s) -> {
			checkInRoomControl.checkIn(required(p, "number"));
			return null;
		});
		add("POST /api/desk/deny", User.ROLE_STAFF, (p, s) -> {
			checkInRoomControl.denyCheckIn(required(p, "number"));
			return null;
		});
		add("POST /api/desk/payment-method", User.ROLE_STAFF, (p, s) -> {
			checkOutRoomControl.changePaymentMethod(required(p, "number"), paymentMethod(p));
			return null;
		});
		add("POST /api/desk/payment", User.ROLE_STAFF, (p, s) -> {
			checkOutRoomControl.confirmPayment(required(p, "number"));
			return null;
		});
		add("POST /api/desk/checkout", User.ROLE_STAFF, (p, s) -> {
			checkOutRoomControl.checkOutReservation(required(p, "number"));
			return null;
		});
	}

	private void add(String methodAndPath, String role, Action action) {
		routes.put(methodAndPath, new Route(role, action));
	}

	Object handle(String method, String path, Map<String, String> params, Session session)
			throws AppException, ApiException {
		Route route = routes.get(method + " " + path);
		if (route == null) {
			throw new ApiException(404, "Unknown request");
		}
		if (route.role != null) {
			if (session.user == null) {
				throw new ApiException(401, "Log in to continue");
			}
			if (!route.role.equals(session.user.getRole())) {
				throw new ApiException(403, "This account cannot do that");
			}
		}
		return route.action.run(params, session);
	}

	// ---------------------------------------------------------------- accounts

	private Object login(Map<String, String> params, Session session) throws AppException,
			ApiException {
		String role = required(params, "role");
		if (!User.ROLE_CUSTOMER.equals(role) && !User.ROLE_STAFF.equals(role)) {
			throw new ApiException(400, "Unknown kind of account");
		}
		session.user = loginControl.login(role, required(params, "username").trim(), required(
				params, "password"));
		return describe(session.user);
	}

	private Object register(Map<String, String> params, Session session) throws AppException,
			ApiException {
		session.user = loginControl.registerCustomer(required(params, "username").trim(),
				required(params, "password"), required(params, "name").trim());
		return describe(session.user);
	}

	// ---------------------------------------------------------------- customer

	private Object ownReservations(Map<String, String> params, Session session)
			throws AppException {
		return describeAll(reserveRoomControl.getCustomerReservations(session.user.getUsername()));
	}

	private Object quote(Map<String, String> params, Session session) throws AppException,
			ApiException {
		Quote quote = reserveRoomControl.quote(date(params, "checkIn"), date(params, "checkOut"),
				guests(params), params.get("exclude"));
		Room room = quote.getRoom();
		return Json.object("room", room.getRoomNumber(), "capacity", room.getCapacity(),
				"pricePerNight", room.getPrice(), "nights", quote.getNights(), "total", quote
						.getTotalPrice());
	}

	// ---------------------------------------------------------------- payments

	private static Object paymentMethods() {
		List<Object> result = new ArrayList<Object>();
		for (PaymentMethod method : PaymentMethod.values()) {
			result.add(Json.object("code", method.getCode(), "label", method.getLabel(), "online",
					method.isOnline()));
		}
		return result;
	}

	// -------------------------------------------------------------- parameters

	private static String required(Map<String, String> params, String name) throws ApiException {
		String value = params.get(name);
		if (value == null) {
			throw new ApiException(400, "Missing value: " + name);
		}
		return value;
	}

	/**
	 * Browsers send dates as yyyy-mm-dd
	 */
	private static Date date(Map<String, String> params, String name) throws ApiException {
		String value = required(params, name);
		Date date = value.matches("\\d{4}-\\d{2}-\\d{2}") ? DateUtil.convertToDate(value.replace(
				'-', '/')) : null;
		if (date == null) {
			throw new ApiException(400, "Choose both a check-in and a check-out date");
		}
		return date;
	}

	private static int guests(Map<String, String> params) throws ApiException {
		try {
			return Integer.parseInt(required(params, "guests"));
		}
		catch (NumberFormatException e) {
			throw new ApiException(400, "Enter the number of guests");
		}
	}

	private static PaymentMethod paymentMethod(Map<String, String> params) throws ApiException {
		PaymentMethod method = PaymentMethod.fromCode(required(params, "method"));
		if (method == null) {
			throw new ApiException(400, "Choose a payment method");
		}
		return method;
	}

	// --------------------------------------------------------------- responses

	private static Object describe(User user) {
		return user == null ? null : Json.object("username", user.getUsername(), "name", user
				.getName(), "role", user.getRole());
	}

	private List<Object> describeAll(List<Reservation> reservations) throws AppException {
		List<Object> result = new ArrayList<Object>();
		for (Reservation reservation : reservations) {
			result.add(describe(reservation));
		}
		return result;
	}

	private Map<String, Object> describe(Reservation reservation) throws AppException {
		ReservationStatus status = reservation.getStatus();
		Room room = reserveRoomControl.getRoom(reservation);
		Payment payment = checkOutRoomControl.getPayment(reservation.getReservationNumber());
		return Json.object("number", reservation.getReservationNumber(), "customer", reservation
				.getCustomerId(), "room", room.getRoomNumber(), "capacity", room.getCapacity(),
				"checkIn", isoDate(reservation.getCheckInDate()), "checkOut", isoDate(reservation
						.getCheckOutDate()), "nights", reservation.nights(), "guests", reservation
						.getGuests(), "total", room.priceFor(reservation.nights()), "status", status
						.getLabel(), "canEdit", status.isEditable(), "canCancel", status
						.canMoveTo(ReservationStatus.CANCELLED), "canCheckOut", status
						.canMoveTo(ReservationStatus.CHECKED_OUT), "paid", payment != null
						&& payment.isPaid(), "method", payment == null ? null : payment.getMethod()
						.getCode());
	}

	private static String isoDate(Date date) {
		return DateUtil.convertToString(date).replace('/', '-');
	}
}
