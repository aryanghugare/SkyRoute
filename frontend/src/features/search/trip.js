import { calendarDay } from '@/lib/format'

export const CABINS = {
  ECONOMY: 'Economy',
  PREMIUM_ECONOMY: 'Premium economy',
  BUSINESS: 'Business',
  FIRST: 'First',
}

export const MAX_TRAVELERS = 9

/** The search lives in the address, so it can be shared, bookmarked and reached with the back button. */
export function readTrip(params) {
  const travelers = Number(params.get('travelers'))
  const date = params.get('date') ?? ''
  return {
    from: (params.get('from') ?? '').toUpperCase(),
    to: (params.get('to') ?? '').toUpperCase(),
    date: /^\d{4}-\d{2}-\d{2}$/.test(date) && date >= calendarDay() ? date : '',
    travelers: Number.isInteger(travelers) && travelers >= 1 && travelers <= MAX_TRAVELERS ? travelers : 1,
    cabin: CABINS[params.get('cabin')] ? params.get('cabin') : 'ECONOMY',
  }
}

export const tripPath = (trip) => `/flights?${new URLSearchParams(trip)}`
