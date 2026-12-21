import { useState, type FormEvent } from 'react'
import { get, messageOf, type Quote, type Stay } from './api'
import { count, nextDay, today, yen } from './format'
import { KeyTag } from './KeyTag'

/** Asks for dates and guests, shows the room and price they give, then books or changes the stay */
export function StayForm(props: {
  initial: Stay
  /** Reservation being changed; its own room counts as free */
  exclude?: string
  action: (quote: Quote) => string
  onAccept: (stay: Stay) => Promise<void>
}) {
  const [stay, setStay] = useState(props.initial)
  const [quote, setQuote] = useState<Quote | null>(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  function change(next: Stay) {
    if (next.checkIn && next.checkOut <= next.checkIn) next.checkOut = nextDay(next.checkIn)
    setStay(next)
    setQuote(null)
    setError('')
  }

  async function run(work: () => Promise<void>) {
    if (busy) return
    setBusy(true)
    setError('')
    try {
      await work()
    } catch (e) {
      setError(messageOf(e))
    }
    setBusy(false)
  }

  function search(event: FormEvent) {
    event.preventDefault()
    run(async () => setQuote(await get<Quote>('quote', { ...stay, ...(props.exclude && { exclude: props.exclude }) })))
  }

  function accept() {
    run(async () => {
      await props.onAccept(stay)
      setQuote(null)
    })
  }

  return (
    <form className="stay" onSubmit={search}>
      <fieldset>
        <label>
          Check-in
          <input
            type="date"
            required
            min={today()}
            value={stay.checkIn}
            onChange={(e) => change({ ...stay, checkIn: e.target.value })}
          />
        </label>
        <label>
          Check-out
          <input
            type="date"
            required
            min={stay.checkIn ? nextDay(stay.checkIn) : undefined}
            value={stay.checkOut}
            onChange={(e) => {
              setStay({ ...stay, checkOut: e.target.value })
              setQuote(null)
              setError('')
            }}
          />
        </label>
        <label>
          Guests
          <select value={stay.guests} onChange={(e) => change({ ...stay, guests: Number(e.target.value) })}>
            {[1, 2, 3, 4].map((n) => <option key={n}>{n}</option>)}
          </select>
        </label>
        <button className={quote ? undefined : 'primary'}>Find a room</button>
      </fieldset>
      {error && <p className="error" role="alert">{error}</p>}
      {quote && (
        <div className="quote" role="status">
          <KeyTag room={quote.room} capacity={quote.capacity} />
          <div>
            <strong>Room {quote.room}, for up to {count(quote.capacity, 'guest')}</strong>
            <span>{count(quote.nights, 'night')} at {yen(quote.pricePerNight)} a night</span>
          </div>
          <strong className="total">{yen(quote.total)}</strong>
          <button type="button" className="primary" disabled={busy} onClick={accept}>{props.action(quote)}</button>
        </div>
      )}
    </form>
  )
}
