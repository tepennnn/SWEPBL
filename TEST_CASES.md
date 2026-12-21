# Test cases

What the automated tests check. The ID is in the name of each test.

**For the team:** the tests only prove that the code does what this list says. Please check that the
"Expected result" column is what the hotel should really do.

## Run the tests

Booking rules only (Java 11 or later): run `hrs.BookingRulesTest` in Eclipse, from the `Waseda-SE` project.

Everything (also needs Node 22, a JDK on the PATH and Google Chrome):

    cd frontend
    npm install
    npm test

You do not need to start the database or the app. The tests use a database in memory, built from
`setup.sql`, and never open `mydb`.

## Booking rules

In `Waseda-SE/test/hrs/BookingRulesTest.java`.

| ID | Situation and action | Expected result |
| --- | --- | --- |
| **Rooms** | | |
| B01 | The app starts with an empty database | 999 rooms: 1-333 for 1 guest at 8,000 yen, 334-666 for 2 at 12,000 yen, 667-999 for 4 at 20,000 yen |
| B02 | The app starts again | No rooms are added twice |
| B03 | Two customers book the same nights for 1 guest | The first gets room 1, the second room 2 |
| B04 | Book for 2, 3 and 4 guests | Rooms 334, 667 and 668 |
| B05 | 11 bookings for the same nights | Rooms 1 to 11 in number order (10 comes after 9, not after 1) |
| B06 | A guest leaves room 1 on the day another arrives | Both get room 1 |
| B07 | Stays overlap by one night | They get different rooms |
| B08 | All 1-guest rooms are taken, 1 guest books | Gets room 334, at the 2-guest price |
| B09 | All 4-guest rooms are taken, 3 guests book | Refused: no available rooms |
| **Dates and price** | | |
| B10 | 3 nights for 2 guests | 36,000 yen |
| B11 | Stays across a month end, New Year and 29 February | Nights are counted correctly |
| B12 | Look up a price without booking | Nothing is booked |
| B13 | Check-out on or before the check-in day | Refused |
| B14 | Check-in today, and check-in yesterday | Today is accepted, yesterday is refused |
| B15 | 0 guests or 5 guests | Refused |
| **Changing and cancelling** | | |
| B16 | Make a stay longer while the room is free | Keeps the same room |
| B17 | Make a stay longer into another guest's nights | Moves to the next free room |
| B18 | Change from 1 guest to 4 | Moves to room 667 |
| B19 | Change to dates that make no sense | Refused, and the booking stays as it was |
| B20 | Cancel a booking | The room is free again |
| B21 | Look at the booking list | Customers see only their own bookings |
| B22 | Change, cancel or check out another customer's booking | Refused |
| **Check-in and check-out** | | |
| B23 | Staff check a guest in | An unpaid bill for the whole stay is created |
| B24 | Staff deny a check-in | The booking closes and the room is free again |
| B25 | Staff check out a guest who has not paid | Refused, and the guest stays checked in |
| B26 | Staff confirm the payment, then check out | The stay ends and the room is free again |
| B27 | Staff confirm the same payment twice | The second time is refused |
| B28 | A customer checks out | The bill is paid at the same time |
| B29 | Staff check out a room nobody is checked in to | Refused |
| B30 | Check in, deny, change or cancel a checked-in stay | Refused |
| B31 | Check out a booking before check-in | Refused |
| B32 | Reopen a cancelled or finished booking | Refused |
| **Payment methods** | | |
| B40 | Staff change how a guest pays | A new bill is cash. It can be changed to credit card or mobile until it is paid, then no more |
| B41 | A customer checks out alone and chooses cash | Refused: cash is only possible at the front desk |
| B42 | A customer who paid at the desk checks out alone | Does not pay again, and the method stays as staff recorded it |
| B43 | The app starts on a database from before payment methods | Bills are kept, and count as cash |
| **Accounts** | | |
| B33 | Create an account, then log in | Works |
| B34 | Log in with a wrong password or unknown username | Refused, with the same message for both |
| B35 | Use a customer account on the staff login, or the reverse | Refused |
| B36 | Create an account with a taken username | Refused |
| B37 | Blank username, or a password under 4 characters | Refused |
| **Text UI** | | |
| B38 | Check out, and answer "n" to "Has the guest paid?" | The guest stays checked in |
| B39 | Check out, and answer "y" | The payment is confirmed and the stay ends |
| B44 | Check out, and answer "m" | The payment method can be changed, then check-out goes on |

## Web API

In `frontend/tests/api.test.mjs`.

| ID | Situation and action | Expected result |
| --- | --- | --- |
| A01 | Any customer or staff request without logging in | Refused |
| A02 | A customer sends staff requests | Refused |
| A03 | Staff send customer requests | Refused |
| A04 | A customer sends another customer's reservation number | Refused |
| A05 | Dates that do not exist, or text where a number belongs | Refused, and nothing is booked |
| A06 | 40 bookings at the same moment | 40 different rooms |
| A07 | Two guests are checked in to one room, staff check out the later one | Only that guest is checked out |
| A08 | Use an old login after logging out | Refused |
| A09 | Another website sends a request for a logged-in user | Refused |
| A10 | A name in Japanese or with special characters | Kept exactly |
| A11 | Ask the server for files outside the web folder | Refused |
| A12 | Pay with a method that does not exist | Refused, and the bill stays as it was |

## Pages in the browser

In `frontend/tests/browser.test.mjs`. One walkthrough in Google Chrome, where each step continues from the last.

| ID | Step | Expected result |
| --- | --- | --- |
| W01 | Create an account | Different passwords are refused, then an empty booking list opens |
| W02 | Find a room and book it | Room and price are shown before anything is booked |
| W03 | Change the booking to 3 guests | Moves to room 667 |
| W04 | Cancel a booking | "Keep booking" keeps it, "Cancel booking" cancels it |
| W05 | Log out, then log in as staff with a wrong and a right password | The fields can be typed in every time |
| W06 | Check a guest in, change the payment method, confirm the payment, check out | "Check out" can only be clicked after the payment |
| W07 | Log in as the customer again and reload the page | The stay shows as checked out, and the login is kept |
| W08 | Use a phone-sized window | Nothing is cut off at the side |
| W09 | The customer checks out alone | Can choose credit card or mobile payment, not cash |

## Not tested

- The server and the text UI booking the same room at the same moment. This can still go wrong.
- The database failing in the middle of a check-in.
- Browsers other than Chrome.
