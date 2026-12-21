export type Role = 'customer' | 'staff'

export interface User {
  username: string
  name: string
  role: Role
}

export interface Stay {
  checkIn: string
  checkOut: string
  guests: number
}

export interface Reservation extends Stay {
  number: string
  /** null when the booking was made at the desk */
  customer: string | null
  room: string
  capacity: number
  nights: number
  total: number
  status: string
  canEdit: boolean
  canCancel: boolean
  canCheckOut: boolean
  paid: boolean
  /** Code of the payment method; null before check-in, when there is no bill yet */
  method: string | null
}

export interface PaymentMethod {
  code: string
  label: string
  /** Customers can use it without the front desk */
  online: boolean
}

export interface Quote {
  room: string
  capacity: number
  pricePerNight: number
  nights: number
  total: number
}

type Values = Record<string, string | number>

let onSessionEnded = () => {}

/** Called when the server no longer knows the session, for example after a restart */
export function setSessionEndedHandler(handler: () => void) {
  onSessionEnded = handler
}

function encode(values: Values | Stay) {
  return new URLSearchParams(Object.entries(values).map(([key, value]) => [key, String(value)]))
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response
  let body
  try {
    response = await fetch(`/api/${path}`, init)
    body = await response.json()
  } catch {
    throw new Error('The hotel server is not responding. Check that it is running, then try again.')
  }
  if (!response.ok) {
    if (response.status === 401) onSessionEnded()
    throw new Error(body.error)
  }
  return body
}

export function get<T>(path: string, values: Values | Stay = {}) {
  return request<T>(`${path}?${encode(values)}`)
}

export function post<T = null>(path: string, values: Values | Stay = {}) {
  return request<T>(path, {
    method: 'POST',
    headers: { 'X-HRS-Request': '1' },
    body: encode(values),
  })
}

export function messageOf(error: unknown) {
  return error instanceof Error ? error.message : String(error)
}
