import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { calendarDay } from '@/lib/format'
import { flight, pageOf } from '@/test/data'
import { openApp, sessionOf, stubGateway } from '@/test/helpers'

const OWNER = sessionOf('ROLE_AIRLINE_OWNER', 'Kabir Mehta')
const AIRLINE = { id: 1, name: 'Kestrel Air', iataCode: 'K7', icaoCode: 'KTR', country: 'India', status: 'ACTIVE' }

const aircraft = (id, code, changes = {}) => ({
  id,
  code,
  manufacturer: 'Airbus',
  model: 'A321neo',
  seatingCapacity: 186,
  economySeats: 174,
  premiumEconomySeats: 0,
  businessSeats: 12,
  firstClassSeats: 0,
  status: 'ACTIVE',
  ...changes,
})

test('the overview adds up the week ahead', async () => {
  const tomorrow = calendarDay(1)
  const departure = (id, changes) =>
    flight(id, { departureTime: `${tomorrow}T09:30:00`, totalSeats: 100, status: 'SCHEDULED', ...changes })
  stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/aircrafts': [aircraft(1, 'VT-KSA'), aircraft(2, 'VT-KSB', { status: 'MAINTENANCE' })],
    'GET /api/flights': pageOf([{ id: 1 }], 6),
    'GET /api/flight-instances': (url) =>
      pageOf(
        url.searchParams.get('date') === tomorrow
          ? [
              departure(1, { availableSeats: 40 }),
              departure(2, { availableSeats: 90 }),
              departure(3, { availableSeats: 0, status: 'CANCELLED' }),
            ]
          : [],
      ),
  })
  openApp('/airline', OWNER)

  expect(await screen.findByRole('heading', { name: 'Overview' })).toBeInTheDocument()
  const tile = (label) => within(screen.getByText(label, { selector: 'dt' }).closest('div'))
  await waitFor(() => expect(tile('Seats sold').getByText('70')).toBeInTheDocument())
  expect(tile('Seats sold').getByText('of 200, 35%')).toBeInTheDocument()
  expect(tile('Departures').getByText('2')).toBeInTheDocument()
  expect(tile('Aircraft in service').getByText('of 2 in the fleet')).toBeInTheDocument()
  expect(tile('Routes').getByText('6')).toBeInTheDocument()
  // The chart says in words what its bars show.
  expect(screen.getByText(/: 70 of 200 seats sold on 2 departures$/)).toBeInTheDocument()
  expect(screen.getAllByText('Scheduled')).toHaveLength(2)
})

test('an owner adds an aircraft and retires another', async () => {
  let fleet = [aircraft(1, 'VT-KSA')]
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/airports': [],
    'GET /api/aircrafts': () => fleet,
    'POST /api/aircrafts': () => {
      fleet = [...fleet, aircraft(2, 'VT-KSB', { model: 'A320neo', seatingCapacity: 180, economySeats: 180, businessSeats: 0 })]
      return fleet[1]
    },
    'DELETE /api/aircrafts/1': () => {
      fleet = fleet.map((one) => (one.id === 1 ? { ...one, status: 'RETIRED' } : one))
      return fleet[0]
    },
  })
  openApp('/airline/aircraft', OWNER)

  expect(await screen.findByText('186 seats: 174 economy, 12 business')).toBeInTheDocument()
  await userEvent.click(screen.getByRole('link', { name: 'Add aircraft' }))
  await userEvent.type(await screen.findByLabelText('Registration'), 'vt-ksb')
  await userEvent.type(screen.getByLabelText('Manufacturer'), 'Airbus')
  await userEvent.type(screen.getByLabelText('Model'), 'A320neo')
  await userEvent.click(screen.getByRole('button', { name: 'Add aircraft' }))
  expect(await screen.findByText('Enter the seats of at least one cabin')).toBeInTheDocument()

  await userEvent.type(screen.getByLabelText('Economy'), '180')
  await userEvent.click(screen.getByRole('button', { name: 'Add aircraft' }))
  expect(await screen.findByText('180 seats: 180 economy')).toBeInTheDocument()
  expect(requests.find(({ method }) => method === 'POST').body).toEqual({
    code: 'VT-KSB',
    manufacturer: 'Airbus',
    model: 'A320neo',
    economySeats: 180,
  })

  await userEvent.click(screen.getByRole('button', { name: 'Retire VT-KSA' }))
  await userEvent.click(screen.getByRole('button', { name: 'Retire' }))
  expect(await screen.findByText('Retired')).toBeInTheDocument()
  expect(screen.queryByRole('button', { name: 'Retire VT-KSA' })).not.toBeInTheDocument()
})

test('editing an aircraft sends the whole aircraft', async () => {
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/airports': [],
    'GET /api/aircrafts': [aircraft(1, 'VT-KSA', { rangeKm: 7400 })],
    'PUT /api/aircrafts/1': aircraft(1, 'VT-KSA'),
  })
  openApp('/airline/aircraft/1', OWNER)

  await userEvent.selectOptions(await screen.findByLabelText('Status'), 'MAINTENANCE')
  await userEvent.click(screen.getByRole('button', { name: 'Save changes' }))
  await waitFor(() => expect(requests.some(({ method }) => method === 'PUT')).toBe(true))
  expect(requests.find(({ method }) => method === 'PUT').body).toEqual({
    code: 'VT-KSA',
    manufacturer: 'Airbus',
    model: 'A321neo',
    economySeats: 174,
    businessSeats: 12,
    rangeKm: 7400,
    status: 'MAINTENANCE',
  })
})

test('the sections stay closed until the airline is approved', async () => {
  stubGateway({ 'GET /api/airlines/mine': { ...AIRLINE, status: 'PENDING' } })
  const { router } = openApp('/airline/aircraft', OWNER)
  expect(await screen.findByText('Waiting for approval')).toBeInTheDocument()
  expect(router.state.location.pathname).toBe('/airline')
})
