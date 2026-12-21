const dayFormat = new Intl.DateTimeFormat('en-GB', {
  weekday: 'short',
  day: 'numeric',
  month: 'short',
  year: 'numeric',
  timeZone: 'UTC',
})

export function day(isoDate: string) {
  return dayFormat.format(new Date(isoDate)).replace(',', '')
}

export function yen(amount: number) {
  return `${amount.toLocaleString('en-US')} yen`
}

export function count(amount: number, noun: string) {
  return `${amount} ${noun}${amount === 1 ? '' : 's'}`
}

/** Today in the user's own time zone, as yyyy-mm-dd */
export function today() {
  const now = new Date()
  return new Date(now.getTime() - now.getTimezoneOffset() * 60_000).toISOString().slice(0, 10)
}

export function nextDay(isoDate: string) {
  const date = new Date(isoDate)
  date.setUTCDate(date.getUTCDate() + 1)
  return date.toISOString().slice(0, 10)
}
