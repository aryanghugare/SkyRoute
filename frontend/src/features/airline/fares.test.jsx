import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { DELHI, MUMBAI, pageOf } from '@/test/data'
import { openApp, sessionOf, stubGateway } from '@/test/helpers'

const OWNER = sessionOf('ROLE_AIRLINE_OWNER', 'Kabir Mehta')
const AIRLINE = { id: 1, name: 'Kestrel Air', iataCode: 'K7', icaoCode: 'KTR', country: 'India', status: 'ACTIVE' }
const FLIGHTS = pageOf([
  { id: 1, flightNumber: 'K7101', aircraftId: 7, departureAirport: DELHI, arrivalAirport: MUMBAI, active: true },
  { id: 2, flightNumber: 'K7202', aircraftId: 7, departureAirport: MUMBAI, arrivalAirport: DELHI, active: true },
])
const CABINS = [
  { id: 31, aircraftId: 7, type: 'ECONOMY' },
  { id: 32, aircraftId: 7, type: 'BUSINESS' },
]

const fare = (changes = {}) => ({
  id: 9,
  name: 'Saver',
  type: 'STANDARD',
  flightId: 1,
  cabinClassId: 31,
  cabinClass: 'ECONOMY',
  baseFare: 4000,
  taxesAndFees: 480,
  airlineFees: 199,
  totalPrice: 4679,
  currency: 'INR',
  benefits: { complimentaryMeals: true },
  rules: null,
  baggagePolicy: null,
  ...changes,
})
const RULES = {
  id: 4,
  fareId: 9,
  ruleName: 'Standard',
  refundable: true,
  changeable: true,
  changeFee: 1500,
  cancellationFee: 2500,
  refundDeadlineDays: 1,
  changeDeadlineHours: 4,
}
const BAGS = { id: 6, fareId: 9, name: 'Standard', cabinPieces: 1, cabinWeightPerPiece: 7, checkInPieces: 1, checkInWeightPerPiece: 15 }

test('the list shows what a fare still misses and filters by flight', async () => {
  stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/flights': FLIGHTS,
    'GET /api/fares': [
      fare({ rules: RULES, baggagePolicy: BAGS }),
      fare({ id: 10, name: 'Flex', flightId: 2, cabinClass: 'BUSINESS', totalPrice: 15999 }),
    ],
  })
  const { router } = openApp('/airline/fares', OWNER)

  expect(await screen.findByText('Complete')).toBeInTheDocument()
  expect(screen.getByText('No rules, no baggage')).toBeInTheDocument()
  expect(screen.getByText('₹15,999')).toBeInTheDocument()

  await userEvent.selectOptions(screen.getByLabelText('Flight'), 'K7 202, BOM to DEL')
  expect(screen.queryByText('Saver')).not.toBeInTheDocument()
  expect(screen.getByText('Flex')).toBeInTheDocument()
  expect(router.state.location.search).toBe('?flight=2')
  expect(screen.getByRole('link', { name: 'Add fare' })).toHaveAttribute('href', '/airline/fares/new?flight=2')
})

test('a new fare is added, then gets its rules and its baggage', async () => {
  let saved
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/flights': FLIGHTS,
    'GET /api/cabin-classes/aircraft/7': CABINS,
    'POST /api/fares': () => (saved = fare()),
    'GET /api/fares/9': () => saved,
    'POST /api/fare-rules': () => {
      saved = { ...saved, rules: RULES }
      return RULES
    },
    'POST /api/baggage-policies': () => {
      saved = { ...saved, baggagePolicy: BAGS }
      return BAGS
    },
  })
  const { router } = openApp('/airline/fares/new?flight=1', OWNER)

  // The cabins are those of the aircraft that flies the flight of the link.
  await userEvent.selectOptions(await screen.findByLabelText('Cabin'), await screen.findByRole('option', { name: 'Economy' }))
  await userEvent.type(screen.getByLabelText('Name'), 'Saver')
  await userEvent.click(screen.getByRole('button', { name: 'Add fare' }))
  expect(await screen.findByText('Enter the base fare')).toBeInTheDocument()

  await userEvent.type(screen.getByLabelText('Base fare'), '4000')
  await userEvent.type(screen.getByLabelText(/^Taxes and fees/), '480')
  await userEvent.type(screen.getByLabelText(/^Airline fees/), '199')
  expect(screen.getByText('₹4,679')).toBeInTheDocument()
  await userEvent.click(screen.getByLabelText('Meal'))
  await userEvent.click(screen.getByRole('button', { name: 'Add fare' }))

  await waitFor(() => expect(router.state.location.pathname).toBe('/airline/fares/9'))
  const sent = requests.find(({ method, url }) => method === 'POST' && url.pathname === '/api/fares').body
  expect(sent).toMatchObject({ flightId: 1, cabinClassId: 31, name: 'Saver', type: 'STANDARD', baseFare: 4000, taxesAndFees: 480, airlineFees: 199 })
  expect(sent.benefits).toMatchObject({ complimentaryMeals: true, loungeAccess: false })

  expect(await screen.findByText('Saver has no rules yet, so travelers are told nothing about it.')).toBeInTheDocument()
  await userEvent.click(screen.getByLabelText('Cancelling gives money back'))
  await userEvent.type(screen.getByLabelText(/^Change fee/), '1500')
  await userEvent.type(screen.getByLabelText(/^Cancellation fee/), '2500')
  await userEvent.type(screen.getByLabelText(/^Refund deadline/), '1')
  await userEvent.type(screen.getByLabelText(/^Change deadline/), '4')
  await userEvent.click(screen.getByRole('button', { name: 'Add rules' }))
  // The same sentence travelers get on the booking pages.
  expect(
    await screen.findByText(
      'Travelers read: date change for ₹1,500 until 4 hours before departure, refund minus a fee of ₹2,500 until 1 day before departure.',
    ),
  ).toBeInTheDocument()
  expect(requests.find(({ url }) => url.pathname === '/api/fare-rules').body).toEqual({
    fareId: 9,
    ruleName: 'Standard',
    changeable: true,
    refundable: true,
    changeFee: 1500,
    cancellationFee: 2500,
    refundDeadlineDays: 1,
    changeDeadlineHours: 4,
  })

  await userEvent.type(screen.getByLabelText(/^Cabin bag, kg/), '7')
  await userEvent.type(screen.getByLabelText(/^Checked bag, kg/), '15')
  await userEvent.click(screen.getByRole('button', { name: 'Add baggage' }))
  expect(
    await screen.findByText('Travelers read: cabin bag 1 bag, up to 7 kg, checked bag 1 bag, up to 15 kg.'),
  ).toBeInTheDocument()
  expect(requests.find(({ url }) => url.pathname === '/api/baggage-policies').body).toEqual({
    fareId: 9,
    name: 'Standard',
    description: null,
    cabinPieces: 1,
    cabinWeightPerPiece: 7,
    checkInPieces: 1,
    checkInWeightPerPiece: 15,
    priorityBaggage: false,
  })
  expect(screen.getByRole('button', { name: 'Save rules' })).toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'Save baggage' })).toBeInTheDocument()
})

test('a fare is changed and its rules can be removed', async () => {
  let saved = fare({ rules: RULES, baggagePolicy: BAGS })
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/flights': FLIGHTS,
    'GET /api/fares/9': () => saved,
    'PUT /api/fares/9': () => (saved = { ...saved, baseFare: 4500, totalPrice: 5179 }),
    'DELETE /api/fare-rules/4': () => {
      saved = { ...saved, rules: null }
      return null
    },
  })
  openApp('/airline/fares/9', OWNER)

  expect(await screen.findByRole('heading', { name: 'Saver on K7 101' })).toBeInTheDocument()
  expect(screen.getByLabelText('Meal')).toBeChecked()
  const price = screen.getByLabelText('Base fare')
  await userEvent.clear(price)
  await userEvent.type(price, '4500')
  await userEvent.click(screen.getByRole('button', { name: 'Save fare' }))
  await waitFor(() => expect(requests.some(({ method }) => method === 'PUT')).toBe(true))
  expect(requests.find(({ method }) => method === 'PUT').body).toMatchObject({ flightId: 1, cabinClassId: 31, baseFare: 4500 })

  const rules = within(screen.getByRole('group', { name: 'Changes and refunds' }).closest('form'))
  await userEvent.click(rules.getByRole('button', { name: 'Remove' }))
  await userEvent.click(screen.getByRole('button', { name: 'Remove' }))
  expect(await screen.findByText('Saver has no rules yet, so travelers are told nothing about it.')).toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'Add rules' })).toBeInTheDocument()
})
