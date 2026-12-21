import { useState } from 'react'
import { post, type Reservation, type StayingGuest } from './api'
import { ConfirmModal, type Confirmation } from './ConfirmModal'
import { yen } from './format'
import { StayRow } from './StayRow'
import { useList } from './useList'

const customerOf = (stay: Reservation) => stay.customer ?? 'Walk-in guest'

export function DeskPage() {
  const arrivals = useList<Reservation>('desk/arrivals')
  const guests = useList<StayingGuest>('desk/guests')
  const [tab, setTab] = useState<'in' | 'out'>('in')
  const [notice, setNotice] = useState('')
  const [ask, setAsk] = useState<Confirmation | null>(null)

  async function send(action: string, stay: Reservation, done: string) {
    await post(`desk/${action}`, { number: stay.number })
    setNotice(done)
    await Promise.all([arrivals.reload(), guests.reload()])
  }

  function askCheckIn(stay: Reservation) {
    setAsk({
      title: `Check in to room ${stay.room}?`,
      text: `${customerOf(stay)}, reservation ${stay.number}. The bill will be ${yen(stay.total)}.`,
      action: 'Confirm check-in',
      run: () => send('checkin', stay, `${customerOf(stay)} is checked in to room ${stay.room}.`),
    })
  }

  function askDeny(stay: Reservation) {
    setAsk({
      title: 'Deny this check-in?',
      text: `${customerOf(stay)}, reservation ${stay.number}. The booking closes and room ${stay.room} becomes free. You cannot undo this.`,
      action: 'Deny check-in',
      danger: true,
      run: () => send('deny', stay, `Check-in denied. Room ${stay.room} is free for those dates.`),
    })
  }

  function askPayment(stay: Reservation) {
    setAsk({
      title: 'Confirm this payment?',
      text: `${customerOf(stay)} in room ${stay.room} has paid ${yen(stay.total)}.`,
      action: 'Confirm payment',
      run: () => send('payment', stay, `Payment confirmed for room ${stay.room}. You can check the guest out now.`),
    })
  }

  function askCheckOut(stay: Reservation) {
    setAsk({
      title: `Check out room ${stay.room}?`,
      text: `${customerOf(stay)} has paid. The room becomes free.`,
      action: 'Check out',
      run: () => send('checkout', stay, `Room ${stay.room} is checked out and free.`),
    })
  }

  const list = tab === 'in' ? arrivals : guests

  return (
    <>
      <h1>Front desk</h1>
      <div className="tabs">
        <button type="button" aria-pressed={tab === 'in'} onClick={() => setTab('in')}>
          Check-in ({arrivals.items?.length ?? 0})
        </button>
        <button type="button" aria-pressed={tab === 'out'} onClick={() => setTab('out')}>
          Check-out ({guests.items?.length ?? 0})
        </button>
        <button type="button" className="link" onClick={() => { arrivals.reload(); guests.reload() }}>Refresh</button>
      </div>
      <p className="notice" role="status">{notice}</p>
      {list.error && <p className="error" role="alert">{list.error}</p>}
      {list.items?.length === 0 && (
        <p>{tab === 'in' ? 'No bookings are waiting for check-in.' : 'No guests are staying right now.'}</p>
      )}
      <ul className="stays">
        {tab === 'in'
          ? arrivals.items?.map((stay) => (
              <StayRow key={stay.number} stay={stay} note={customerOf(stay)}>
                <button type="button" onClick={() => askDeny(stay)}>Deny</button>
                <button type="button" className="primary" onClick={() => askCheckIn(stay)}>Confirm check-in</button>
              </StayRow>
            ))
          : guests.items?.map((stay) => (
              <StayRow key={stay.number} stay={stay} note={`${customerOf(stay)}, ${stay.paid ? 'paid' : 'not paid'}`}>
                {!stay.paid && <button type="button" className="primary" onClick={() => askPayment(stay)}>Confirm payment</button>}
                <button type="button" className={stay.paid ? 'primary' : undefined} disabled={!stay.paid} onClick={() => askCheckOut(stay)}>
                  Check out
                </button>
              </StayRow>
            ))}
      </ul>
      {ask && <ConfirmModal ask={ask} onClose={() => setAsk(null)} />}
    </>
  )
}
