import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { DELHI, MUMBAI, pageOf } from '@/test/data'
import { openApp, sessionOf, stubGateway } from '@/test/helpers'

const OWNER = sessionOf('ROLE_AIRLINE_OWNER', 'Kabir Mehta')
const AIRLINE = { id: 1, name: 'Kestrel Air', iataCode: 'K7', icaoCode: 'KTR', country: 'India', status: 'ACTIVE' }
const FLIGHTS = pageOf([
  { id: 1, flightNumber: 'K7101', aircraftId: 7, departureAirport: DELHI, arrivalAirport: MUMBAI, active: true },
])
const CABINS = [
  { id: 31, aircraftId: 7, type: 'ECONOMY' },
  { id: 32, aircraftId: 7, type: 'BUSINESS' },
]
const MEALS = [
  { id: 4, code: 'VGML', name: 'Paneer wrap', mealType: 'Vegetarian', dietaryInfo: 'No nuts', available: true },
  { id: 5, code: 'CHML', name: 'Chicken biryani', mealType: 'Chicken', available: false },
]
const INSURANCE = { id: 8, type: 'TRAVEL_PROTECTION', name: 'Trip cover', description: null, details: {} }
const BAG = { id: 9, type: 'BAGGAGE', name: 'Extra bag 15 kg', description: 'One more checked bag', details: {} }

const sent = (requests, method, path) => requests.find((one) => one.method === method && one.url.pathname === path)?.body

test('a meal of the menu goes on a flight at its own price and can be hidden there', async () => {
  let served = []
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/flights': FLIGHTS,
    'GET /api/meals': MEALS,
    'GET /api/flight-meals/flight/1/all': () => served,
    'POST /api/flight-meals': () => {
      served = [{ id: 21, flightId: 1, mealId: 4, name: 'Paneer wrap', price: 350, available: true }]
      return served[0]
    },
    'PUT /api/flight-meals/21': () => {
      served = [{ ...served[0], available: false }]
      return served[0]
    },
  })
  const { router } = openApp('/airline/meals', OWNER)

  expect(await screen.findByText('Vegetarian, No nuts')).toBeInTheDocument()
  expect(screen.getByText('Paused')).toBeInTheDocument()

  await userEvent.selectOptions(await screen.findByLabelText('Flight'), 'K7 101, DEL to BOM')
  expect(router.state.location.search).toBe('?flight=1')
  expect(await screen.findByText('K7 101 sells no meals yet.')).toBeInTheDocument()

  await userEvent.click(screen.getByRole('button', { name: 'Add to flight' }))
  expect(await screen.findByText('Choose a meal', { selector: 'p' })).toBeInTheDocument()
  await userEvent.selectOptions(screen.getByLabelText('Meal'), 'Paneer wrap')
  await userEvent.type(screen.getByLabelText('Price ₹'), '350')
  await userEvent.click(screen.getByRole('button', { name: 'Add to flight' }))

  expect(await screen.findByText('On sale')).toBeInTheDocument()
  expect(sent(requests, 'POST', '/api/flight-meals')).toEqual({ flightId: 1, mealId: 4, price: 350, available: true })
  // A meal can be on a flight once, so it leaves the choice.
  expect(within(screen.getByLabelText('Meal')).queryByRole('option', { name: 'Paneer wrap' })).not.toBeInTheDocument()

  await userEvent.click(screen.getByRole('button', { name: 'Hide Paneer wrap on K7 101' }))
  expect(await screen.findByText('Hidden')).toBeInTheDocument()
  expect(sent(requests, 'PUT', '/api/flight-meals/21')).toEqual({ flightId: 1, mealId: 4, price: 350, available: false })
})

test('a new meal is checked and saved with its code in capitals', async () => {
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/flights': FLIGHTS,
    'GET /api/meals': MEALS,
    'POST /api/meals': { id: 6 },
  })
  const { router } = openApp('/airline/meals/new', OWNER)

  await userEvent.type(await screen.findByLabelText('Code'), 'fp ml')
  await userEvent.type(screen.getByLabelText('Name'), 'Fruit plate')
  await userEvent.click(screen.getByRole('button', { name: 'Add meal' }))
  expect(await screen.findByText('2 to 10 letters or digits, e.g. VGML')).toBeInTheDocument()
  expect(screen.getByText('Enter the kind of meal')).toBeInTheDocument()

  await userEvent.clear(screen.getByLabelText('Code'))
  await userEvent.type(screen.getByLabelText('Code'), 'fpml')
  await userEvent.type(screen.getByLabelText('Kind of meal'), 'Fruit')
  await userEvent.type(screen.getByLabelText(/^Order ahead/), '24')
  await userEvent.click(screen.getByRole('button', { name: 'Add meal' }))

  await waitFor(() => expect(router.state.location.pathname).toBe('/airline/meals'))
  expect(sent(requests, 'POST', '/api/meals')).toMatchObject({
    code: 'FPML',
    name: 'Fruit plate',
    mealType: 'Fruit',
    dietaryInfo: null,
    advanceBookingHours: 24,
    available: true,
  })
})

test('a new insurance opens its own page, where it gets what it covers', async () => {
  let catalog = [BAG]
  let coverages = []
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/ancillaries': () => catalog,
    'POST /api/ancillaries': () => {
      catalog = [BAG, INSURANCE]
      return INSURANCE
    },
    'GET /api/insurance-coverages/ancillary/8': () => coverages,
    'POST /api/insurance-coverages': () => {
      coverages = [{ id: 3, ancillaryId: 8, coverageType: 'BAGGAGE_LOSS', name: 'Lost bags', coverageAmount: 20000 }]
      return coverages[0]
    },
  })
  const { router } = openApp('/airline/extras/new', OWNER)

  await userEvent.selectOptions(await screen.findByLabelText('Kind of extra'), 'Insurance')
  await userEvent.type(screen.getByLabelText('Name'), 'Trip cover')
  await userEvent.click(screen.getByRole('button', { name: 'Add extra' }))

  await waitFor(() => expect(router.state.location.pathname).toBe('/airline/extras/8'))
  expect(sent(requests, 'POST', '/api/ancillaries')).toMatchObject({ type: 'TRAVEL_PROTECTION', name: 'Trip cover' })
  expect(await screen.findByText('Nothing yet, so travelers cannot see what Trip cover pays for.')).toBeInTheDocument()

  // Two forms on this page have a field called name; each label still leads to its own box.
  expect(screen.getByLabelText('Name of the cover')).not.toBe(screen.getByLabelText('Name'))
  await userEvent.selectOptions(screen.getByLabelText('Covered'), 'Lost baggage')
  await userEvent.type(screen.getByLabelText('Name of the cover'), 'Lost bags')
  await userEvent.type(screen.getByLabelText('Pays up to ₹'), '20000')
  await userEvent.click(screen.getByRole('button', { name: 'Add cover' }))

  expect(await screen.findByText('Lost baggage, up to ₹20,000')).toBeInTheDocument()
  expect(sent(requests, 'POST', '/api/insurance-coverages')).toMatchObject({
    ancillaryId: 8,
    coverageType: 'BAGGAGE_LOSS',
    name: 'Lost bags',
    coverageAmount: 20000,
  })
  // Each kind of cover can be on an insurance once.
  expect(within(screen.getByLabelText('Covered')).queryByRole('option', { name: 'Lost baggage' })).not.toBeInTheDocument()
})

test('an extra is sold per cabin of a flight and can be included in the fare', async () => {
  let sold = []
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/flights': FLIGHTS,
    'GET /api/ancillaries': [BAG, INSURANCE],
    'GET /api/cabin-classes/aircraft/7': CABINS,
    'GET /api/flight-cabin-ancillaries/flight/1/all': () => sold,
    'POST /api/flight-cabin-ancillaries': () => {
      sold = [
        { id: 40, flightId: 1, ancillaryId: 9, cabinClass: 'BUSINESS', name: 'Extra bag 15 kg', price: 0, maxQuantity: 2, includedInFare: true, available: true },
      ]
      return sold[0]
    },
  })
  openApp('/airline/extras?flight=1', OWNER)

  expect(await screen.findByText('K7 101 sells no extras yet.')).toBeInTheDocument()
  await userEvent.selectOptions(screen.getByLabelText('Extra'), 'Extra bag 15 kg')
  await userEvent.selectOptions(await screen.findByLabelText('Cabin'), 'Business')
  await userEvent.click(screen.getByRole('button', { name: 'Add to flight' }))
  expect(await screen.findByText('Enter the price')).toBeInTheDocument()

  await userEvent.click(screen.getByLabelText(/^Included in the fare/))
  await userEvent.type(screen.getByLabelText(/^Most per traveler/), '2')
  await userEvent.click(screen.getByRole('button', { name: 'Add to flight' }))

  expect(await screen.findByText('Business, up to 2 per traveler')).toBeInTheDocument()
  expect(screen.getByText('Included')).toBeInTheDocument()
  expect(sent(requests, 'POST', '/api/flight-cabin-ancillaries')).toEqual({
    flightId: 1,
    ancillaryId: 9,
    cabinClassId: 32,
    price: 0,
    maxQuantity: 2,
    includedInFare: true,
    available: true,
  })
})

test('sales show today, the month, the best of the last days and each month', async () => {
  const sales = (bookings, revenue) => ({ bookings, passengers: bookings * 2, revenue })
  stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/bookings/airline/statistics': {
      today: sales(1, 9358),
      thisMonth: sales(3, 28074),
      last30Days: [
        { date: '2027-01-03', sales: sales(0, 0) },
        { date: '2027-01-04', sales: sales(2, 18716) },
        { date: '2027-01-05', sales: sales(1, 9358) },
      ],
      last12Months: [
        { month: '2026-12', sales: sales(4, 40000) },
        { month: '2027-01', sales: sales(3, 28074) },
      ],
    },
  })
  openApp('/airline/sales', OWNER)

  expect(await screen.findByText('1 booking, 2 travelers')).toBeInTheDocument()
  expect(screen.getByText('3 bookings, 6 travelers')).toBeInTheDocument()
  expect(screen.getByText('₹28,074 in all. Best day: Mon, 4 Jan with ₹18,716.')).toBeInTheDocument()
  const rows = screen.getAllByRole('row')
  // Newest month first.
  expect(within(rows[1]).getByRole('rowheader')).toHaveTextContent('Jan 2027')
  expect(within(rows[2]).getByText('₹40,000')).toBeInTheDocument()
})

test('the audit log filters by what happened and keeps the filter in the address', async () => {
  const entry = (id, action, detail, actorRole) => ({
    id,
    bookingId: id,
    reference: `SR7K2M${id}`,
    action,
    actorId: 5,
    actorRole,
    detail,
    createdAt: '2027-01-05T04:00:00Z',
  })
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/bookings/airline/audit': (url) =>
      url.searchParams.get('action') === 'REFUND_DUE'
        ? pageOf([entry(2, 'REFUND_DUE', 'Refund of ₹4,679 is due', null)])
        : pageOf([entry(1, 'CONFIRMED', 'Payment received', 'ROLE_CUSTOMER'), entry(2, 'REFUND_DUE', 'Refund of ₹4,679 is due', null)], 45),
  })
  const { router } = openApp('/airline/audit', OWNER)

  expect(await screen.findByText('Payment received')).toBeInTheDocument()
  expect(screen.getByText('Traveler')).toBeInTheDocument()
  expect(screen.getByText('Page 1 of 3')).toBeInTheDocument()

  await userEvent.selectOptions(screen.getByLabelText('What happened'), 'Refund due')
  await waitFor(() => expect(screen.queryByText('Payment received')).not.toBeInTheDocument())
  expect(screen.getByText('System')).toBeInTheDocument()
  expect(router.state.location.search).toBe('?action=REFUND_DUE')
  expect(requests.at(-1).url.searchParams.get('action')).toBe('REFUND_DUE')
  expect(screen.queryByText('Page 1 of 3')).not.toBeInTheDocument()
})
