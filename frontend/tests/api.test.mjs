// Tests of the web API, listed in TEST_CASES.md
import assert from 'node:assert/strict'
import net from 'node:net'
import { after, before, test } from 'node:test'
import { startServer } from './server.mjs'

let server
before(async () => { server = await startServer(8098) })
after(() => server?.stop())

const day = (offset) => new Date(Date.now() + offset * 86_400_000).toISOString().slice(0, 10)

function client() {
  let cookie = ''
  return async (method, path, values = {}, headers = { 'X-HRS-Request': '1' }) => {
    const query = new URLSearchParams(values)
    const response = await fetch(`${server.url}/api/${path}${method === 'GET' ? `?${query}` : ''}`, {
      method,
      headers: { ...headers, cookie },
      body: method === 'POST' ? query : undefined,
    })
    const setCookie = response.headers.get('set-cookie')
    if (setCookie) cookie = setCookie.split(';')[0]
    return { status: response.status, body: await response.json(), setCookie, cookie }
  }
}

let customers = 0
async function customer(name = 'Test Customer') {
  const request = client()
  const username = `customer${++customers}`
  const { status } = await request('POST', 'register', { username, password: 'pw12', name })
  assert.equal(status, 200)
  return request
}

async function staff() {
  const request = client()
  const { body } = await request('POST', 'login', { role: 'staff', username: 'staff', password: 'staff123' })
  assert.equal(body.role, 'staff')
  return request
}

const CUSTOMER_ROUTES = [
  ['GET', 'reservations'], ['GET', 'quote'], ['POST', 'reservations/book'], ['POST', 'reservations/change'],
  ['POST', 'reservations/cancel'], ['POST', 'reservations/checkout'],
]
const STAFF_ROUTES = [
  ['GET', 'desk/arrivals'], ['GET', 'desk/guests'], ['POST', 'desk/checkin'], ['POST', 'desk/deny'],
  ['POST', 'desk/payment'], ['POST', 'desk/checkout'], ['POST', 'desk/payment-method'],
]

test('A01 without logging in, every customer and staff request is refused', async () => {
  for (const [method, path] of [...CUSTOMER_ROUTES, ...STAFF_ROUTES]) {
    assert.equal((await client()(method, path)).status, 401, path)
  }
})

test('A02 customers cannot use staff requests', async () => {
  const request = await customer()
  for (const [method, path] of STAFF_ROUTES) assert.equal((await request(method, path)).status, 403, path)
})

test('A03 staff cannot use customer requests', async () => {
  const request = await staff()
  for (const [method, path] of CUSTOMER_ROUTES) assert.equal((await request(method, path)).status, 403, path)
})

test('A04 a customer cannot cancel, change or check out somebody else\'s booking', async () => {
  const [alice, bob] = [await customer(), await customer()]
  const stay = { checkIn: day(10), checkOut: day(12), guests: 1 }
  const { number } = (await alice('POST', 'reservations/book', stay)).body
  for (const action of ['cancel', 'change', 'checkout']) {
    const { status, body } = await bob('POST', `reservations/${action}`, { ...stay, number, method: 'mobile' })
    assert.equal(status, 400)
    assert.equal(body.error, 'Reservation belongs to another customer')
  }
  assert.equal((await alice('GET', 'reservations')).body[0].status, 'Booked')
})

test('A05 dates and guests that make no sense are refused', async () => {
  const request = await customer()
  const good = { checkIn: day(10), checkOut: day(12), guests: 1 }
  for (const bad of [
    { checkIn: '2099-02-31', checkOut: '2099-03-05' }, { checkIn: `${day(10)}abc` }, { checkIn: '' },
    { checkOut: day(10) }, { checkIn: day(-3) }, { guests: 'two' }, { guests: 5 },
  ]) {
    assert.equal((await request('POST', 'reservations/book', { ...good, ...bad })).status, 400, JSON.stringify(bad))
  }
  assert.deepEqual((await request('GET', 'reservations')).body, [])
})

test('A06 40 bookings at the same moment get 40 different rooms', async () => {
  const clients = [await customer(), await customer()]
  const stay = { checkIn: day(100), checkOut: day(102), guests: 1 }
  const bookings = await Promise.all(
    Array.from({ length: 40 }, (_, i) => clients[i % 2]('POST', 'reservations/book', stay)),
  )
  assert.equal(new Set(bookings.map(({ body }) => body.room)).size, 40)
  assert.equal(new Set(bookings.map(({ body }) => body.number)).size, 40)
})

test('A07 staff check out the guest they picked, even if the next guest is already checked in', async () => {
  const [first, second, desk] = [await customer(), await customer(), await staff()]
  const a = (await first('POST', 'reservations/book', { checkIn: day(200), checkOut: day(202), guests: 2 })).body
  const b = (await second('POST', 'reservations/book', { checkIn: day(202), checkOut: day(203), guests: 2 })).body
  assert.equal(a.room, b.room)
  for (const { number } of [a, b]) await desk('POST', 'desk/checkin', { number })
  await desk('POST', 'desk/payment', { number: b.number })
  assert.equal((await desk('POST', 'desk/checkout', { number: b.number })).status, 200)
  const staying = (await desk('GET', 'desk/guests')).body.map(({ number }) => number)
  assert.deepEqual(staying, [a.number])
})

test('A08 logging out ends the session, also for a copied cookie', async () => {
  const request = await customer()
  const { cookie } = await request('GET', 'reservations')
  await request('POST', 'logout')
  const response = await fetch(`${server.url}/api/reservations`, { headers: { cookie } })
  assert.equal(response.status, 401)
})

test('A09 other websites cannot act for a logged-in user', async () => {
  const request = client()
  const login = { role: 'staff', username: 'staff', password: 'staff123' }
  const { setCookie } = await request('POST', 'login', login)
  assert.match(setCookie, /HttpOnly/)
  assert.match(setCookie, /SameSite=Strict/)
  assert.equal((await request('POST', 'desk/deny', { number: '1' }, {})).status, 403)
})

test('A10 names in Japanese and with special characters are kept', async () => {
  const name = '山田 "Taro" <b>'
  const request = await customer(name)
  assert.equal((await request('GET', 'session')).body.name, name)
})

test('A12 a payment method that does not exist is refused', async () => {
  const [request, desk] = [await customer(), await staff()]
  const { number } = (await request('POST', 'reservations/book', { checkIn: day(300), checkOut: day(301), guests: 1 })).body
  await desk('POST', 'desk/checkin', { number })
  assert.equal((await desk('POST', 'desk/payment-method', { number, method: 'gold' })).status, 400)
  assert.equal((await request('POST', 'reservations/checkout', { number, method: 'gold' })).status, 400)
  const [bill] = (await request('GET', 'reservations')).body
  assert.deepEqual([bill.method, bill.paid, bill.status], ['cash', false, 'Checked in'])
})

test('A11 files outside the web folder cannot be downloaded', async () => {
  for (const path of ['/../src/app/web/Api.java', '/%2e%2e/src/app/web/Api.java']) {
    const answer = await new Promise((resolve, reject) => {
      const socket = net.connect(8098, 'localhost', () =>
        socket.write(`GET ${path} HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n`))
      let text = ''
      socket.on('data', (part) => { text += part })
      socket.on('end', () => resolve(text))
      socket.on('error', reject)
    })
    assert.match(answer, /^HTTP\/1.1 404/, path)
  }
})
