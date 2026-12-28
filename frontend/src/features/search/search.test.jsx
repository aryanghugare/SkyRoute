import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { AIRPORTS, flight, pageOf } from '@/test/data'
import { openApp, stubGateway } from '@/test/helpers'

import { readTrip } from './trip'

const RESULTS = '/flights?from=DEL&to=BOM&date=2099-01-05&travelers=2&cabin=ECONOMY'

test('typing a city and searching opens the results of that route', async () => {
  const requests = stubGateway({
    'GET /api/airports': AIRPORTS,
    'GET /api/flights/search': pageOf([flight(1), flight(2, { availableSeats: 3 })]),
  })
  const { router } = openApp('/')

  const from = screen.getByRole('combobox', { name: 'From' })
  await waitFor(() => expect(from).toBeEnabled())
  await userEvent.type(from, 'del{Enter}')
  expect(from).toHaveValue('Delhi (DEL)')

  // The start is no longer offered as the destination.
  await userEvent.click(screen.getByRole('combobox', { name: 'To' }))
  const airports = within(screen.getByRole('listbox', { name: 'To' })).getAllByRole('option')
  expect(airports.map((option) => option.textContent)).toEqual([
    expect.stringContaining('Mumbai'),
    expect.stringContaining('Pune'),
  ])
  await userEvent.keyboard('{ArrowDown}{ArrowUp}{Enter}')
  await userEvent.selectOptions(screen.getByLabelText('Travelers'), '2')
  await userEvent.click(screen.getByRole('button', { name: 'Search flights' }))

  const cards = await screen.findAllByRole('article')
  expect(router.state.location.search).toContain('from=DEL&to=BOM')
  expect(cards).toHaveLength(2)
  expect(within(cards[0]).getByText('₹10,000')).toBeInTheDocument()
  expect(within(cards[1]).getByText('Only 3 seats left')).toBeInTheDocument()
  const search = requests.find(({ url }) => url.pathname === '/api/flights/search').url.searchParams
  expect(Object.fromEntries(search)).toMatchObject({ departureAirportId: '1', arrivalAirportId: '2', passengers: '2' })
})

test('an incomplete search says what is missing', async () => {
  stubGateway({ 'GET /api/airports': AIRPORTS })
  openApp('/')

  await userEvent.click(screen.getByRole('button', { name: 'Search flights' }))

  expect(await screen.findByText('Choose where you start')).toBeInTheDocument()
  expect(screen.getByText('Choose where you go')).toBeInTheDocument()
})

test('a failed search can be tried again', async () => {
  let down = true
  stubGateway({
    'GET /api/airports': AIRPORTS,
    'GET /api/flights/search': () =>
      down ? { status: 503, body: { message: 'Search is not available right now' } } : pageOf([flight(1)]),
  })
  openApp(RESULTS)

  expect(await screen.findByText('Search is not available right now')).toBeInTheDocument()
  down = false
  await userEvent.click(screen.getByRole('button', { name: 'Try again' }))
  expect(await screen.findByRole('article')).toBeInTheDocument()
})

test('nonsense in the address falls back to safe values', () => {
  expect(readTrip(new URLSearchParams('from=del&travelers=99&cabin=ROOF&date=2001-01-01'))).toEqual({
    from: 'DEL',
    to: '',
    date: '',
    travelers: 1,
    cabin: 'ECONOMY',
  })
})
