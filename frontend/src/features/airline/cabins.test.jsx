import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { openApp, sessionOf, stubGateway } from '@/test/helpers'

const OWNER = sessionOf('ROLE_AIRLINE_OWNER', 'Kabir Mehta')
const AIRLINE = { id: 1, name: 'Kestrel Air', iataCode: 'K7', icaoCode: 'KTR', country: 'India', status: 'ACTIVE' }
const FLEET = [
  {
    id: 7,
    code: 'VT-KSA',
    model: 'A321neo',
    status: 'ACTIVE',
    economySeats: 12,
    premiumEconomySeats: 0,
    businessSeats: 4,
    firstClassSeats: 0,
  },
]
const ECONOMY = { id: 31, airlineId: 1, aircraftId: 7, type: 'ECONOMY', description: null }
const NO_MAP = { status: 404, body: { message: 'This cabin has no seat map yet' } }

/** What the server makes of a 2-2 layout: windows cost 300, extra legroom 900 more. */
function seatMap(rows, legroomRows = []) {
  const seats = rows.flatMap((row) =>
    ['A', 'B', 'C', 'D'].map((letter, index) => {
      const window = index === 0 || index === 3
      return {
        id: row * 10 + index,
        seatNumber: `${row}${letter}`,
        rowNumber: row,
        columnLetter: letter,
        type: window ? 'WINDOW' : 'AISLE',
        extraLegroom: legroomRows.includes(row),
        blocked: false,
        surcharge: (window ? 300 : 0) + (legroomRows.includes(row) ? 900 : 0),
      }
    }),
  )
  return { id: 5, cabinClassId: 31, cabinClass: 'ECONOMY', name: 'Economy', layout: '2-2', firstRow: rows[0], totalRows: rows.length, seats }
}

test('a cabin is set up and gets its seats', async () => {
  let cabins = []
  let map = NO_MAP
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/aircrafts': FLEET,
    'GET /api/cabin-classes/aircraft/7': () => cabins,
    'POST /api/cabin-classes': () => {
      cabins = [ECONOMY]
      return ECONOMY
    },
    'GET /api/cabin-classes/31': ECONOMY,
    'GET /api/seat-maps/cabin-class/31': () => map,
    'POST /api/seat-maps': () => (map = seatMap([4, 5, 6], [4])),
  })
  openApp('/airline/cabins', OWNER)

  // Only the cabins the aircraft has seats for are offered.
  expect(await screen.findByText('12 seats on the aircraft')).toBeInTheDocument()
  expect(screen.getByText('4 seats on the aircraft')).toBeInTheDocument()
  expect(screen.queryByText('First')).not.toBeInTheDocument()
  await userEvent.click(screen.getByRole('button', { name: 'Set up Economy' }))
  expect(requests.find(({ method }) => method === 'POST').body).toEqual({ aircraftId: 7, type: 'ECONOMY' })

  await userEvent.type(await screen.findByLabelText('Layout'), '2-2')
  await userEvent.type(screen.getByLabelText('First row'), '4')
  await userEvent.type(screen.getByLabelText('Number of rows'), '4')
  await userEvent.click(screen.getByRole('button', { name: 'Create seats' }))
  expect(await screen.findByText('The aircraft has only 12 seats in this cabin')).toBeInTheDocument()

  await userEvent.clear(screen.getByLabelText('Number of rows'))
  await userEvent.type(screen.getByLabelText('Number of rows'), '3')
  expect(screen.getByText('12 of 12 seats')).toBeInTheDocument()
  await userEvent.type(screen.getByLabelText(/^Extra legroom rows/), '4')
  await userEvent.type(screen.getByLabelText(/^Window surcharge/), '300')
  await userEvent.type(screen.getByLabelText(/^Legroom surcharge/), '900')
  await userEvent.click(screen.getByRole('button', { name: 'Create seats' }))

  expect(await screen.findByRole('button', { name: 'Seat 4A, window, extra legroom, ₹1,200 extra' })).toBeInTheDocument()
  expect(screen.getByRole('button', { name: 'Seat 6B, aisle' })).toBeInTheDocument()
  expect(requests.find(({ url, method }) => method === 'POST' && url.pathname === '/api/seat-maps').body).toEqual({
    cabinClassId: 31,
    name: 'Economy',
    layout: '2-2',
    firstRow: 4,
    totalRows: 3,
    extraLegroomRows: [4],
    windowSurcharge: 300,
    aisleSurcharge: 0,
    extraLegroomSurcharge: 900,
  })
  // The form now shows what the seats say, ready to be replaced.
  await waitFor(() => expect(screen.getByLabelText(/^Window surcharge/)).toHaveValue('300'))
  expect(screen.getByLabelText(/^Legroom surcharge/)).toHaveValue('900')
  expect(screen.getByRole('button', { name: 'Replace seats' })).toBeInTheDocument()
})

test('a single seat can be blocked and priced', async () => {
  let map = seatMap([4, 5])
  const requests = stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/aircrafts': FLEET,
    'GET /api/cabin-classes/31': ECONOMY,
    'GET /api/seat-maps/cabin-class/31': () => map,
    'PUT /api/seats/51': () => {
      const seats = map.seats.map((seat) => (seat.id === 51 ? { ...seat, blocked: true, surcharge: 150 } : seat))
      map = { ...map, seats }
      return seats.find((seat) => seat.id === 51)
    },
  })
  openApp('/airline/cabins/31', OWNER)

  await userEvent.click(await screen.findByRole('button', { name: 'Seat 5B, aisle' }))
  await userEvent.click(screen.getByLabelText('Blocked'))
  await userEvent.clear(screen.getByLabelText('Extra ₹'))
  await userEvent.type(screen.getByLabelText('Extra ₹'), '150')
  await userEvent.click(screen.getByRole('button', { name: 'Save seat' }))

  expect(await screen.findByRole('button', { name: 'Seat 5B, aisle, blocked, ₹150 extra' })).toBeInTheDocument()
  expect(requests.find(({ method }) => method === 'PUT').body).toEqual({ extraLegroom: false, blocked: true, surcharge: 150 })
})

test('the list says which cabins are on sale', async () => {
  stubGateway({
    'GET /api/airlines/mine': AIRLINE,
    'GET /api/aircrafts': FLEET,
    'GET /api/cabin-classes/aircraft/7': [ECONOMY, { ...ECONOMY, id: 32, type: 'BUSINESS' }],
    'GET /api/seat-maps/cabin-class/31': seatMap([4, 5, 6]),
    'GET /api/seat-maps/cabin-class/32': NO_MAP,
  })
  openApp('/airline/cabins', OWNER)

  expect(await screen.findByText('Economy: 2-2, rows 4 to 6, 12 seats')).toBeInTheDocument()
  expect(screen.getByText('On sale')).toBeInTheDocument()
  expect(await screen.findByText('No seat map')).toBeInTheDocument()
})
