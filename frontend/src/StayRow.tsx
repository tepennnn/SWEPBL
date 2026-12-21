import type { ReactNode } from 'react'
import type { Reservation } from './api'
import { count, day, yen } from './format'
import { KeyTag } from './KeyTag'

export function StayRow(props: { stay: Reservation; note: ReactNode; children?: ReactNode }) {
  const { stay } = props
  return (
    <li>
      <KeyTag room={stay.room} capacity={stay.capacity} />
      <div className="when">
        <strong>{day(stay.checkIn)} to {day(stay.checkOut)}</strong>
        <span>{count(stay.nights, 'night')}, {count(stay.guests, 'guest')}</span>
        <span className="number">Reservation {stay.number}</span>
      </div>
      <div className="money">
        <strong>{yen(stay.total)}</strong>
        <span>{props.note}</span>
      </div>
      <div className="row-actions">{props.children}</div>
    </li>
  )
}
