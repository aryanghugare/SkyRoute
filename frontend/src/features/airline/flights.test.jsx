import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { calendarDay } from '@/lib/format'
import { AIRPORTS, DELHI, flight as departure, MUMBAI, pageOf, PUNE } from '@/test/data'
import { openApp, sessionOf, stubGateway } from '@/test/helpers'

const OWNER = sessionOf('ROLE_AIRLINE_OWNER', 'Kabir Mehta')
const AIRLINE = { id: 1, name: 'Kestrel Air', iataCode: 'K7', icaoCode: 'KTR', country: 'India', status: 'ACTIVE' }
const FLEET = [{ id: 7, code: 'VT-KSA', model: 'A321neo', manufacturer: 'Airbus', status: 'ACTIVE' }]

const route = (id, flightNumber, changes = {}) => ({
  id,
  flightNumber,
  aircraftId: 7,
  departureAirport: DELHI,
  arrivalAirport: MUMBAI,
  active: true,
  ...changes,
})

const schedule = (changes = {}) => ({
  id: 3,
  flightId: 1,
  flightNumber: 'K7101',
  departureTime: '09:30:00',
  arrivalTime: '11:45:00',
  arrivalDayOffset: 0,
  startDate: '2099-01-05',
  endDate: '2099-01-11',
  recurrenceType: 'DAILY',
  operatingDays: [],
  active: true,
  ...changes,
})

test('an owner adds a flight, deactivates it and cannot delete one with departures', async () => {
  let flights = [route(1, 'K7101')]
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/aircrafts': FLEET,
    'GET /api/airports': AIRPORTS,
    'GET /api/flights': () => pageOf(flights),
    'POST /api/flights': () => {
      flights = [...flights, route(2, 'K7202', { arrivalAirport: PUNE })]
      return flights[1]
    },
    'PATCH /api/flights/2/active': (url) => {
      flights = flights.map((one) => (one.id === 2 ? { ...one, active: url.searchParams.get('value') === 'true' } : one))
      return flights[1]
    },
    'DELETE /api/flights/1': {
      status: 409,
      body: { message: 'This flight has schedules or departures. Deactivate it instead.' },
    },
  })
  openApp('/airline/flights', OWNER)

  expect(await screen.findByText('Delhi (DEL) to Mumbai (BOM)')).toBeInTheDocument()
  await userEvent.click(screen.getByRole('link', { name: 'Add flight' }))
  await userEvent.type(await screen.findByLabelText('Flight number'), '202')
  await userEvent.selectOptions(screen.getByLabelText('From'), 'Delhi (DEL)')
  await userEvent.selectOptions(screen.getByLabelText('To'), 'Delhi (DEL)')
  await userEvent.click(screen.getByRole('button', { name: 'Add flight' }))
  expect(await screen.findByText('Choose a different airport')).toBeInTheDocument()

  await userEvent.selectOptions(screen.getByLabelText('To'), 'Pune (PNQ)')
  await userEvent.click(screen.getByRole('button', { name: 'Add flight' }))
  expect(await screen.findByText('Delhi (DEL) to Pune (PNQ)')).toBeInTheDocument()
  // The only aircraft is chosen already; the airline code is put in front of the number.
  expect(requests.find(({ method }) => method === 'POST').body).toEqual({
    flightNumber: 'K7202',
    aircraftId: 7,
    departureAirportId: DELHI.id,
    arrivalAirportId: PUNE.id,
  })

  await userEvent.click(screen.getByRole('button', { name: 'Deactivate K7 202' }))
  expect(await screen.findByRole('button', { name: 'Activate K7 202' })).toBeInTheDocument()
  expect(screen.getByText('Inactive')).toBeInTheDocument()

  await userEvent.click(screen.getByRole('button', { name: 'Delete K7 101' }))
  await userEvent.click(screen.getByRole('button', { name: 'Delete' }))
  expect(await screen.findByText('This flight has schedules or departures. Deactivate it instead.')).toBeInTheDocument()
})

test('a schedule on chosen days reports what it created and what it skipped', async () => {
  let schedules = []
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/flights': pageOf([route(1, 'K7101'), route(2, 'K7202', { active: false })]),
    'GET /api/flight-schedules': () => schedules,
    'POST /api/flight-schedules': () => {
      schedules = [schedule({ recurrenceType: 'CUSTOM', operatingDays: ['MONDAY', 'FRIDAY'] })]
      return {
        schedule: schedules[0],
        departuresCreated: 7,
        skipped: [{ departureTime: '2099-01-09T09:30:00', reason: 'the aircraft is flying K7303 at that time' }],
      }
    },
  })
  openApp('/airline/schedules/new?flight=1', OWNER)

  // The flight of the link is chosen; an inactive flight is not offered.
  expect(await screen.findByLabelText('Flight')).toHaveValue('1')
  expect(screen.queryByRole('option', { name: /K7 202/ })).not.toBeInTheDocument()
  await userEvent.type(screen.getByLabelText('Leaves at'), '09:30')
  await userEvent.type(screen.getByLabelText('Lands at'), '11:45')
  await userEvent.selectOptions(screen.getByLabelText('How often'), 'On chosen days')
  await userEvent.click(screen.getByRole('button', { name: 'Create departures' }))
  expect(await screen.findByText('Choose at least one day')).toBeInTheDocument()

  await userEvent.click(screen.getByLabelText('Mon'))
  await userEvent.click(screen.getByLabelText('Fri'))
  await userEvent.click(screen.getByRole('button', { name: 'Create departures' }))

  expect(await screen.findByText('K7 101 now has 7 new departures.')).toBeInTheDocument()
  expect(screen.getByText(/the aircraft is flying K7303 at that time/)).toBeInTheDocument()
  expect(await screen.findByText(/^Mon, Fri, /)).toBeInTheDocument()
  expect(requests.find(({ method }) => method === 'POST').body).toEqual({
    flightId: 1,
    departureTime: '09:30',
    arrivalTime: '11:45',
    arrivalDayOffset: 0,
    recurrenceType: 'CUSTOM',
    startDate: calendarDay(1),
    endDate: calendarDay(30),
    operatingDays: ['MONDAY', 'FRIDAY'],
  })
})

test('stopping a schedule says which departures stay', async () => {
  let schedules = [schedule()]
  stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/flight-schedules': () => schedules,
    'DELETE /api/flight-schedules/3': () => {
      schedules = [schedule({ active: false })]
      return { schedule: schedules[0], cancelled: 5, keptWithBookings: ['2099-01-07T09:30:00', '2099-01-08T09:30:00'] }
    },
  })
  openApp('/airline/schedules', OWNER)

  await userEvent.click(await screen.findByRole('button', { name: 'Stop the schedule of K7 101' }))
  await userEvent.click(screen.getByRole('button', { name: 'Stop schedule' }))
  expect(await screen.findByText(/^5 departures were cancelled. 2 departures have bookings and still fly/)).toBeInTheDocument()
  expect(await screen.findByText('Stopped')).toBeInTheDocument()
})

test('the departures of a day can be filtered and one can be cancelled', async () => {
  let status = 'SCHEDULED'
  const one = () => departure(5, { flightNumber: 'K7101', totalSeats: 186, availableSeats: 100, status, gate: 'A4' })
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/flights': pageOf([route(1, 'K7101')]),
    'GET /api/flight-instances': () => pageOf([one()]),
    'GET /api/flight-instances/5': one,
    'PUT /api/flight-instances/5': () => {
      status = 'CANCELLED'
      return one()
    },
  })
  const { router } = openApp('/airline/departures?date=2099-01-05', OWNER)

  expect(await screen.findByText('86 of 186 seats sold')).toBeInTheDocument()
  await userEvent.selectOptions(screen.getByLabelText('Flight'), 'K7 101, DEL to BOM')
  await waitFor(() => expect(router.state.location.search).toBe('?date=2099-01-05&flight=1'))
  const lists = requests.filter(({ url }) => url.pathname === '/api/flight-instances')
  expect(lists.at(-1).url.searchParams.get('flightId')).toBe('1')

  await userEvent.click(await screen.findByRole('link', { name: 'Change K7 101 at 09:30' }))
  await userEvent.selectOptions(await screen.findByLabelText('Status'), 'Cancelled')
  await userEvent.click(screen.getByRole('button', { name: 'Save changes' }))

  // Back in the list of that day. The badge is meant, not the "Cancelled" option of the form that is closing.
  expect(await screen.findByText('Cancelled', { selector: 'span' })).toBeInTheDocument()
  expect(router.state.location.pathname).toBe('/airline/departures')
  expect(router.state.location.search).toBe('?date=2099-01-05')
  expect(requests.find(({ method }) => method === 'PUT').body).toEqual({
    departureTime: '2099-01-05T09:30',
    arrivalTime: '2099-01-05T11:45',
    status: 'CANCELLED',
    terminal: 'T1',
    gate: 'A4',
  })
})

test('a cancelled departure is shown but cannot be changed', async () => {
  stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/flight-instances/5': departure(5, { flightNumber: 'K7101', status: 'CANCELLED' }),
  })
  openApp('/airline/departures/5', OWNER)

  expect(await screen.findByText('This departure is cancelled and can no longer be changed.')).toBeInTheDocument()
  expect(screen.getByLabelText('Status')).toBeDisabled()
  expect(screen.queryByRole('button', { name: 'Save changes' })).not.toBeInTheDocument()
})
