/** The words and colours for the states an aircraft or a departure can be in. */
export const AIRCRAFT_STATUS = {
  ACTIVE: { label: 'In service', tone: 'good' },
  MAINTENANCE: { label: 'In maintenance', tone: 'todo' },
  INACTIVE: { label: 'Out of service', tone: 'quiet' },
  RETIRED: { label: 'Retired', tone: 'quiet' },
}

export const DEPARTURE_STATUS = {
  SCHEDULED: { label: 'Scheduled', tone: 'quiet' },
  BOARDING: { label: 'Boarding', tone: 'todo' },
  DEPARTED: { label: 'Departed', tone: 'todo' },
  IN_AIR: { label: 'In the air', tone: 'todo' },
  LANDED: { label: 'Landed', tone: 'good' },
  ARRIVED: { label: 'Arrived', tone: 'good' },
  COMPLETED: { label: 'Completed', tone: 'good' },
  DELAYED: { label: 'Delayed', tone: 'bad' },
  DIVERTED: { label: 'Diverted', tone: 'bad' },
  CANCELLED: { label: 'Cancelled', tone: 'bad' },
}

export const CABINS = [
  ['economySeats', 'Economy'],
  ['premiumEconomySeats', 'Premium economy'],
  ['businessSeats', 'Business'],
  ['firstClassSeats', 'First'],
]

/** 186 seats: 174 economy, 12 business */
export function seatsOf(aircraft) {
  const cabins = CABINS.filter(([field]) => aircraft[field] > 0).map(
    ([field, name]) => `${aircraft[field]} ${name.toLowerCase()}`,
  )
  return `${aircraft.seatingCapacity} seats: ${cabins.join(', ')}`
}

/** How often a schedule flies. */
export const RECURRENCE = {
  DAILY: 'Every day',
  WEEKLY: 'Once a week',
  CUSTOM: 'On chosen days',
  NONE: 'Once',
}

export const DAYS = [
  ['MONDAY', 'Mon'],
  ['TUESDAY', 'Tue'],
  ['WEDNESDAY', 'Wed'],
  ['THURSDAY', 'Thu'],
  ['FRIDAY', 'Fri'],
  ['SATURDAY', 'Sat'],
  ['SUNDAY', 'Sun'],
]

/** A cabin type of the server: its name and the field of an aircraft that holds its seats. */
export const CABIN_TYPE = {
  ECONOMY: { label: 'Economy', seats: 'economySeats' },
  PREMIUM_ECONOMY: { label: 'Premium economy', seats: 'premiumEconomySeats' },
  BUSINESS: { label: 'Business', seats: 'businessSeats' },
  FIRST: { label: 'First', seats: 'firstClassSeats' },
}
