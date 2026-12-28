import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { AIRPORTS, flight, pageOf } from '@/test/data'
import { openApp, stubGateway } from '@/test/helpers'

import { priceLimits, readFilters, withFilters } from './resultFilters'

const TRIP = '/flights?from=DEL&to=BOM&date=2099-01-05&travelers=1&cabin=ECONOMY'
const KESTREL = { id: 1, name: 'Kestrel Air', alliance: 'Meridian' }
const MONSOON = { id: 2, name: 'Monsoon Airways', alliance: null }
const FARE = {
  name: 'Saver',
  baseFare: 4000,
  taxesAndFees: 480,
  airlineFees: 200,
  totalPrice: 4680,
  currency: 'INR',
  benefits: { complimentaryMeals: true, loungeAccess: false },
  rules: { refundable: true, cancellationFee: 2500, refundDeadlineDays: 1, changeable: false },
  baggagePolicy: { cabinPieces: 1, cabinWeightPerPiece: 7, checkInPieces: 0 },
}
const FLIGHTS = [flight(1, { airline: KESTREL }), flight(2, { airline: MONSOON, lowestFare: FARE })]

/** Two flights, filtered by airline and price like the real service. */
function openResults(address = TRIP) {
  const requests = stubGateway({
    'GET /api/airports': AIRPORTS,
    'GET /api/flights/search': ({ searchParams }) => {
      const ids = searchParams.get('airlineIds')?.split(',').map(Number)
      const max = Number(searchParams.get('maxPrice') ?? Infinity)
      return pageOf(
        FLIGHTS.filter(({ airline, lowestFare }) => (!ids || ids.includes(airline.id)) && lowestFare.totalPrice <= max),
      )
    },
  })
  return { requests, ...openApp(address) }
}

test('a filter changes the address and the flights, and can be cleared', async () => {
  const { router, requests } = openResults()
  expect(await screen.findAllByRole('article')).toHaveLength(2)

  const filters = await screen.findByRole('complementary', { name: 'Filters' })
  await userEvent.click(within(filters).getByLabelText('Monsoon Airways'))

  await waitFor(() => expect(screen.getAllByRole('article')).toHaveLength(1))
  expect(router.state.location.search).toContain('airlines=2')
  // The other airline can still be chosen.
  expect(within(filters).getByLabelText('Kestrel Air')).not.toBeChecked()

  await userEvent.click(within(filters).getByLabelText(/Morning/, { selector: '[name=departs]' }))
  await userEvent.selectOptions(screen.getByLabelText('Sort by'), 'Lowest price')
  await waitFor(() =>
    expect(Object.fromEntries(requests.at(-1).url.searchParams)).toMatchObject({
      airlineIds: '2',
      departureWindow: 'MORNING',
      sortBy: 'PRICE',
    }),
  )

  await userEvent.click(within(filters).getByRole('button', { name: 'Clear all' }))
  await waitFor(() => expect(screen.getAllByRole('article')).toHaveLength(2))
  expect(router.state.location.search).toContain('sort=price')
})

test('filters that match nothing offer a way back', async () => {
  openResults(`${TRIP}&maxPrice=1000`)
  await userEvent.click(await screen.findByRole('button', { name: 'Clear all filters' }))
  expect(await screen.findAllByRole('article')).toHaveLength(2)
})

test('the day after keeps the trip and the filters', async () => {
  const { router } = openResults(`${TRIP}&airlines=2&page=3`)
  await userEvent.click(await screen.findByRole('button', { name: 'Day after' }))
  const params = new URLSearchParams(router.state.location.search)
  expect(Object.fromEntries(params)).toMatchObject({ from: 'DEL', date: '2099-01-06', airlines: '2' })
  expect(params.has('page')).toBe(false)
})

test('fare details list the price, bags and rules', async () => {
  openResults(`${TRIP}&airlines=2`)
  const card = await screen.findByRole('article')
  await userEvent.click(within(card).getByText('Fare details'))
  expect(within(card).getByText('1 bag, up to 7 kg')).toBeVisible()
  expect(within(card).getByText('Not included')).toBeVisible()
  expect(within(card).getByText('Not possible')).toBeVisible()
  expect(within(card).getByText('Minus a fee of ₹2,500 until 1 day before departure')).toBeVisible()
  expect(within(card).getByText('Meals included')).toBeVisible()
})

test('unknown filters in the address are ignored', () => {
  const filters = readFilters(new URLSearchParams('airlines=1,x,-4&departs=LUNCH&sort=constructor&page=0&maxPrice=abc'))
  expect(filters).toMatchObject({ airlines: [1], departs: '', sort: 'departure', page: 1, maxPrice: null })
  expect(withFilters(new URLSearchParams('page=4&airlines=1'), { airlines: [] }).toString()).toBe('')
})

test('price limits are round numbers between the lowest and the highest price', () => {
  expect(priceLimits([4287, 7311])).toEqual([5000, 6000, 7000])
  expect(priceLimits([5000])).toEqual([])
  expect(priceLimits([])).toEqual([])
})
