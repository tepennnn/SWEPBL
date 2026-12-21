// Walkthrough of the pages in Google Chrome, listed in TEST_CASES.md. The steps build on each other.
import assert from 'node:assert/strict'
import { after, before, test } from 'node:test'
import { chromium } from 'playwright-core'
import { startServer } from './server.mjs'

let server, browser, page
before(async () => {
  server = await startServer(8099)
  browser = await chromium.launch({ channel: 'chrome' })
  page = await browser.newPage()
  page.setDefaultTimeout(5000)
  await page.goto(server.url)
})
after(async () => {
  await browser?.close()
  server?.stop()
})

const day = (offset) => new Date(Date.now() + offset * 86_400_000).toISOString().slice(0, 10)
const button = (name, inside = page) => inside.getByRole('button', { name, exact: true })
const dialog = () => page.getByRole('dialog')
const rows = () => page.locator('.stays li')
const see = (text) => page.getByText(text).first().waitFor()

/** Clicks into the field and types with the keyboard, as a person would */
async function type(label, text) {
  const field = page.getByLabel(label, { exact: true })
  await field.click()
  await page.keyboard.press('ControlOrMeta+A')
  await page.keyboard.type(text)
  assert.equal(await field.inputValue(), text)
}

async function book(from, to, guests) {
  await page.getByLabel('Check-in').fill(day(from))
  await page.getByLabel('Check-out').fill(day(to))
  await page.getByLabel('Guests').selectOption(String(guests))
  await button('Find a room').click()
  await page.locator('.quote button').click()
  await see('is booked from')
}

test('W01 creating an account needs matching passwords, then opens an empty booking list', async () => {
  await button('Create an account').click()
  await type('Username', 'hana')
  await type('Full name', 'Hana Sato')
  await type('Password', 'pw1234')
  await type('Repeat password', 'other')
  await button('Create account').click()
  await see('The two passwords are different')
  await type('Repeat password', 'pw1234')
  await button('Create account').click()
  await see('You have no bookings yet')
})

test('W02 the customer sees the room and price, then books', async () => {
  await page.getByLabel('Check-in').fill(day(10))
  await page.getByLabel('Check-out').fill(day(13))
  await page.getByLabel('Guests').selectOption('2')
  await button('Find a room').click()
  await see('Room 334, for up to 2 guests')
  await see('36,000 yen')
  assert.equal(await rows().count(), 0)
  await button('Book room 334').click()
  await see('Room 334 is booked')
  assert.equal(await rows().count(), 1)
})

test('W03 the customer changes a booking to 3 guests and moves to room 667', async () => {
  await button('Change').click()
  await dialog().getByLabel('Guests').selectOption('3')
  await button('Find a room', dialog()).click()
  await button('Save change', dialog()).click()
  await see('Reservation changed: room 667')
})

test('W04 "Keep booking" keeps it, "Cancel booking" cancels it', async () => {
  await book(20, 21, 1)
  await button('Cancel booking').last().click()
  await button('Keep booking', dialog()).click()
  assert.equal(await button('Cancel booking').count(), 2)
  await button('Cancel booking').last().click()
  await button('Cancel booking', dialog()).click()
  await see('Booking for room 1 cancelled')
  await see('Past and cancelled')
})

test('W05 the login fields still work after logging out and after a wrong password', async () => {
  await button('Log out').click()
  await button('Hotel staff login').click()
  await type('Username', 'staff')
  await type('Password', 'wrong')
  await page.keyboard.press('Enter')
  await see('Incorrect username or password')
  await type('Password', 'staff123')
  await page.keyboard.press('Enter')
  await see('Front desk')
})

test('W06 staff check in, confirm the payment, and only then can check out', async () => {
  await button('Confirm check-in').click()
  await button('Confirm check-in', dialog()).click()
  await see('hana is checked in to room 667')
  await page.getByRole('button', { name: /^Check-out \(1\)/ }).click()
  assert.equal(await button('Check out').isDisabled(), true)
  await page.getByLabel('Payment method for room 667').selectOption('Credit card')
  await see('Room 667 pays by: Credit card')
  await button('Confirm payment').click()
  await dialog().getByText('Payment method: Credit card').waitFor()
  await button('Confirm payment', dialog()).click()
  await see('paid (Credit card)')
  await button('Check out').click()
  await button('Check out', dialog()).click()
  await see('Room 667 is checked out and free')
})

test('W07 the customer sees the finished stay, also after reloading the page', async () => {
  await button('Log out').click()
  await button('Customer login').click()
  await type('Username', 'hana')
  await type('Password', 'pw1234')
  await button('Log in').click()
  await see('Checked out')
  await page.reload()
  await see('Checked out')
})

test('W09 a customer checks out alone and pays by mobile, with no cash option', async () => {
  await book(40, 42, 1)
  await button('Log out').click()
  await button('Hotel staff login').click()
  await type('Username', 'staff')
  await type('Password', 'staff123')
  await button('Log in').click()
  await button('Confirm check-in').click()
  await button('Confirm check-in', dialog()).click()
  await see('is checked in to room 1')
  await button('Log out').click()
  await button('Customer login').click()
  await type('Username', 'hana')
  await type('Password', 'pw1234')
  await button('Log in').click()
  await button('Check out and pay').click()
  assert.deepEqual(await dialog().getByRole('radio').count(), 2)
  assert.equal(await dialog().getByLabel('Cash').count(), 0)
  await dialog().getByLabel('Mobile payment').click()
  await button('Check out and pay', dialog()).click()
  await see('You have checked out of room 1')
})

test('W08 the pages fit a phone screen', async () => {
  await page.setViewportSize({ width: 390, height: 800 })
  const overflow = () => page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)
  assert.equal(await overflow(), 0)
  await button('Log out').click()
  await see('Hotel staff login')
  assert.equal(await overflow(), 0)
})
