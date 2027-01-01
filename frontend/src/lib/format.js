const LOCALE = 'en-IN'

/*
 * Flight times come without a zone, e.g. 2027-01-05T09:30:00: the clock at that airport. They are
 * read and written as UTC, so the zone of this device can never shift them.
 */
const asDate = (local) => new Date(`${local.length === 10 ? `${local}T00:00:00` : local}Z`)

const dayFormat = new Intl.DateTimeFormat(LOCALE, { weekday: 'short', day: 'numeric', month: 'short', timeZone: 'UTC' })

export const clock = (local) => local.slice(11, 16)

/** Tue, 5 Jan */
export const day = (local) => dayFormat.format(asDate(local))

/** Tue 5, short enough for the axis of a chart */
export function shortDay(local) {
  const parts = Object.fromEntries(dayFormat.formatToParts(asDate(local)).map(({ type, value }) => [type, value]))
  return `${parts.weekday} ${parts.day}`
}

/** 12 Apr 1995 */
export const calendarDate = (date) =>
  new Intl.DateTimeFormat(LOCALE, { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'UTC' }).format(
    asDate(date),
  )

/** A moment such as 2027-01-05T04:00:00Z, on the clock of this device. */
export const moment = (instant) =>
  new Intl.DateTimeFormat(LOCALE, { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit', hour12: false }).format(
    new Date(instant),
  )

/** M4 11 instead of M411: the airline code is always the first two characters. */
export const flightNumber = (number) => `${number.slice(0, 2)} ${number.slice(2)}`

/** How many days later the flight lands, by the calendar at each airport. */
export const daysLater = (departure, arrival) =>
  Math.round((asDate(arrival.slice(0, 10)) - asDate(departure.slice(0, 10))) / 86_400_000)

export const duration = (minutes) => `${Math.floor(minutes / 60)} h ${String(minutes % 60).padStart(2, '0')} min`

/** The moment of a local time at an airport, in milliseconds. */
export function zonedTime(local, timeZone) {
  const asUtc = asDate(local).getTime()
  const parts = new Intl.DateTimeFormat('sv-SE', { timeZone, dateStyle: 'short', timeStyle: 'medium' }).format(asUtc)
  return asUtc - (asDate(parts.replace(' ', 'T')).getTime() - asUtc)
}

export function money(amount, currency = 'INR') {
  return new Intl.NumberFormat(LOCALE, { style: 'currency', currency, trailingZeroDisplay: 'stripIfInteger' }).format(
    amount,
  )
}

/** 12,480 */
export const count = (number) => new Intl.NumberFormat(LOCALE).format(number)

export const plural = (count, one, many = `${one}s`) => `${count} ${count === 1 ? one : many}`

/** Today plus some days on the calendar of this device, as 2027-01-05. */
export function calendarDay(daysFromToday = 0) {
  const now = new Date()
  const date = new Date(now.getFullYear(), now.getMonth(), now.getDate() + daysFromToday)
  return [date.getFullYear(), date.getMonth() + 1, date.getDate()].map((part) => String(part).padStart(2, '0')).join('-')
}

export function addDays(date, days) {
  const moved = asDate(date)
  moved.setUTCDate(moved.getUTCDate() + days)
  return moved.toISOString().slice(0, 10)
}

/** Feb 2027, from 2027-02 */
export const monthYear = (month) =>
  new Intl.DateTimeFormat(LOCALE, { month: 'short', year: 'numeric', timeZone: 'UTC' }).format(asDate(`${month}-01`))
