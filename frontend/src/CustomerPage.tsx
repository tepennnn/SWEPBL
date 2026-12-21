import { useState } from 'react'
import { post, type PaymentMethod, type Reservation, type Stay } from './api'
import { ConfirmModal, type Confirmation } from './ConfirmModal'
import { day, nextDay, today, yen } from './format'
import { Modal } from './Modal'
import { StayForm } from './StayForm'
import { StayRow } from './StayRow'
import { useList } from './useList'

const checkOutLabel = (stay: Reservation) => (stay.paid ? 'Check out' : 'Check out and pay')

export function CustomerPage() {
  const { items, error, reload } = useList<Reservation>('reservations')
  const methods = useList<PaymentMethod>('payment-methods')
  const [notice, setNotice] = useState('')
  const [ask, setAsk] = useState<Confirmation | null>(null)
  const [editing, setEditing] = useState<Reservation | null>(null)

  async function book(stay: Stay) {
    const booked = await post<Reservation>('reservations/book', stay)
    setNotice(`Room ${booked.room} is booked from ${day(booked.checkIn)}. Your reservation number is ${booked.number}.`)
    await reload()
  }

  async function change(stay: Stay) {
    const changed = await post<Reservation>('reservations/change', { ...stay, number: editing!.number })
    setEditing(null)
    setNotice(`Reservation changed: room ${changed.room}, ${day(changed.checkIn)} to ${day(changed.checkOut)}.`)
    await reload()
  }

  function askCancel(stay: Reservation) {
    setAsk({
      title: 'Cancel this booking?',
      text: `Room ${stay.room}, ${day(stay.checkIn)} to ${day(stay.checkOut)}. You cannot undo this.`,
      action: 'Cancel booking',
      dismiss: 'Keep booking',
      danger: true,
      run: async () => {
        await post('reservations/cancel', { number: stay.number })
        setNotice(`Booking for room ${stay.room} cancelled.`)
        await reload()
      },
    })
  }

  function askCheckOut(stay: Reservation) {
    setAsk({
      title: `Check out of room ${stay.room}?`,
      text: stay.paid
        ? `You have already paid ${yen(stay.total)} at the front desk.`
        : `Your stay costs ${yen(stay.total)}. To pay in cash, go to the front desk.`,
      action: checkOutLabel(stay),
      methods: stay.paid ? undefined : methods.items?.filter((method) => method.online),
      run: async (method) => {
        await post('reservations/checkout', { number: stay.number, method: method || stay.method! })
        setNotice(`You have checked out of room ${stay.room}. Thank you for staying with us.`)
        await reload()
      },
    })
  }

  const active = items?.filter((stay) => stay.canEdit || stay.canCheckOut) ?? []
  const past = items?.filter((stay) => !stay.canEdit && !stay.canCheckOut) ?? []

  return (
    <>
      <h1>Book a room</h1>
      <StayForm
        initial={{ checkIn: today(), checkOut: nextDay(today()), guests: 1 }}
        action={(quote) => `Book room ${quote.room}`}
        onAccept={book}
      />
      <p className="notice" role="status">{notice}</p>

      <h2>Your bookings</h2>
      {error && <p className="error" role="alert">{error}</p>}
      {items && active.length === 0 && <p>You have no bookings yet. Choose your dates above to find a room.</p>}
      <ul className="stays">
        {active.map((stay) => (
          <StayRow key={stay.number} stay={stay} note={stay.status}>
            {stay.canEdit && <button type="button" onClick={() => setEditing(stay)}>Change</button>}
            {stay.canCancel && <button type="button" onClick={() => askCancel(stay)}>Cancel booking</button>}
            {stay.canCheckOut && (
              <button type="button" className="primary" onClick={() => askCheckOut(stay)}>{checkOutLabel(stay)}</button>
            )}
          </StayRow>
        ))}
      </ul>

      {past.length > 0 && (
        <>
          <h2>Past and cancelled</h2>
          <ul className="stays past">
            {past.map((stay) => <StayRow key={stay.number} stay={stay} note={stay.status} />)}
          </ul>
        </>
      )}

      {ask && <ConfirmModal ask={ask} onClose={() => setAsk(null)} />}
      {editing && (
        <Modal title={`Change your booking of room ${editing.room}`} onClose={() => setEditing(null)}>
          <p>New dates or guests can move you to a different room.</p>
          <StayForm
            initial={{ checkIn: editing.checkIn, checkOut: editing.checkOut, guests: editing.guests }}
            exclude={editing.number}
            action={() => 'Save change'}
            onAccept={change}
          />
          <div className="modal-actions">
            <button type="button" onClick={() => setEditing(null)}>Keep as it is</button>
          </div>
        </Modal>
      )}
    </>
  )
}
