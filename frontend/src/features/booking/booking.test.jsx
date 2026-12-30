import { fireEvent, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { AIRPORTS, flight, pageOf } from '@/test/data'
import { openApp, sessionOf, stubGateway } from '@/test/helpers'

const TRAVELER = sessionOf('ROLE_CUSTOMER')
const FARE = { id: 5, name: 'Saver', totalPrice: 5000, currency: 'INR', benefits: {}, rules: null, baggagePolicy: null }
const seat = (id, columnLetter, type, status = 'AVAILABLE') => ({
  id,
  seatNumber: `4${columnLetter}`,
  rowNumber: 4,
  columnLetter,
  type,
  surcharge: columnLetter === 'A' ? 350 : 0,
  extraLegroom: false,
  status,
})
const SEATS = [seat(1, 'A', 'WINDOW'), seat(2, 'B', 'AISLE', 'BOOKED'), seat(3, 'C', 'AISLE')]
const PENDING = {
  id: 9,
  reference: 'QX7K2M',
  status: 'PENDING',
  flight: {
    flightNumber: 'K7101',
    airlineName: 'Kestrel Air',
    departureCity: 'Delhi',
    arrivalCity: 'Mumbai',
    departureTime: '2099-01-05T09:30:00',
    arrivalTime: '2099-01-05T11:45:00',
    durationMinutes: 135,
  },
  cabinClass: 'ECONOMY',
  fare: FARE,
  passengers: [{ id: 1, firstName: 'Asha', lastName: 'Rao', dateOfBirth: '1995-04-12', seatNumber: '4A' }],
  items: [],
  fareTotal: 5000,
  seatTotal: 350,
  totalAmount: 5350,
  currency: 'INR',
  contactName: 'Asha Rao',
  contactEmail: 'asha@example.com',
  contactPhone: '+919876543210',
  refundDue: false,
  expiresAt: '2099-01-01T00:00:00Z',
}
const CONFIRMED = {
  ...PENDING,
  status: 'CONFIRMED',
  passengers: [{ ...PENDING.passengers[0], ticketNumber: '8261234567890' }],
}
const ANSWER = { razorpay_order_id: 'order_1', razorpay_payment_id: 'pay_1', razorpay_signature: 'signed' }

const answers = (changes = {}) => ({
  'GET /api/airports': AIRPORTS,
  'GET /api/flight-instances/7': flight(7),
  'GET /api/fares/flight/7': [FARE],
  'GET /api/seat-instances/flight-instance/7': SEATS,
  'GET /api/flight-meals/flight/7': [],
  'GET /api/flight-cabin-ancillaries/flight/7': [],
  'GET /api/bookings/9': PENDING,
  'GET /api/bookings/9/history': [{ id: 1, action: 'CREATED', createdAt: '2098-12-31T23:45:00Z' }],
  'POST /api/bookings': PENDING,
  'POST /api/bookings/9/payment': { razorpayOrderId: 'order_1', keyId: 'key', amount: 5350, currency: 'INR' },
  ...changes,
})

/** Stands in for the payment window: the traveler pays, or closes it. */
function stubRazorpay(paid = true) {
  const opened = []
  vi.stubGlobal(
    'Razorpay',
    class {
      constructor(options) {
        this.options = options
        opened.push(options)
      }
      open() {
        paid ? this.options.handler(ANSWER) : this.options.modal.ondismiss()
      }
    },
  )
  return opened
}

async function fillInUntilReview() {
  await userEvent.type(await screen.findByLabelText('First name'), 'Asha')
  await userEvent.type(screen.getByLabelText('Last name'), 'Rao')
  fireEvent.change(screen.getByLabelText('Date of birth'), { target: { value: '1995-04-12' } })
  await userEvent.selectOptions(screen.getByLabelText('Gender'), 'Female')
  await userEvent.type(screen.getByLabelText('Mobile number'), '+91 98765 43210')
  await userEvent.click(screen.getByRole('button', { name: 'Continue to seats' }))
  await userEvent.click(await screen.findByRole('button', { name: /Seat 4B.*taken/ }))
  expect(screen.getByRole('button', { name: 'Continue to meals and extras' })).toBeDisabled()
  await userEvent.click(screen.getByRole('button', { name: /Seat 4A/ }))
  await userEvent.click(screen.getByRole('button', { name: 'Continue to meals and extras' }))
  await userEvent.click(await screen.findByRole('button', { name: 'Continue to review' }))
}

test('a traveler books a seat, pays and gets the ticket', async () => {
  let booking = PENDING
  const opened = stubRazorpay()
  const requests = stubGateway(
    answers({
      'GET /api/bookings/9': () => booking,
      'POST /api/payments/verify': () => {
        booking = CONFIRMED
        return { status: 'SUCCESS' }
      },
    }),
  )
  const { router } = openApp('/book?departure=7&travelers=1&cabin=ECONOMY', TRAVELER)

  await fillInUntilReview()
  await userEvent.click(await screen.findByRole('button', { name: 'Pay ₹5,350' }))

  expect(await screen.findByRole('heading', { name: 'Your trip is booked' })).toBeInTheDocument()
  expect(screen.getByText('8261234567890')).toBeInTheDocument()
  expect(router.state.location.pathname).toBe('/bookings/9')
  expect(opened[0]).toMatchObject({ order_id: 'order_1', amount: 535000 })
  const sent = (path) => requests.find(({ method, url }) => method === 'POST' && url.pathname === path).body
  expect(sent('/api/bookings')).toMatchObject({
    flightInstanceId: 7,
    fareId: 5,
    expectedTotal: 5350,
    passengers: [{ firstName: 'Asha', seatInstanceId: 1 }],
    contact: { phone: '+919876543210' },
  })
  expect(sent('/api/payments/verify').razorpaySignature).toBe('signed')
})

test('closing the payment window keeps the booking, and it can be cancelled', async () => {
  stubRazorpay(false)
  let booking = PENDING
  stubGateway(
    answers({
      'GET /api/bookings/9': () => booking,
      'PATCH /api/bookings/9/cancel': () => (booking = { ...PENDING, status: 'CANCELLED' }),
    }),
  )
  openApp('/bookings/9', TRAVELER)

  await userEvent.click(await screen.findByRole('button', { name: 'Pay ₹5,350' }))
  expect(await screen.findByText(/closed before you paid/)).toBeInTheDocument()
  await userEvent.click(screen.getByRole('button', { name: 'Cancel booking' }))
  expect(await screen.findByRole('heading', { name: 'This booking is cancelled' })).toBeInTheDocument()
})

test('a payment that could not be checked never asks to pay again', async () => {
  stubRazorpay()
  let down = true
  let booking = PENDING
  stubGateway(
    answers({
      'GET /api/bookings/9': () => booking,
      'POST /api/payments/verify': () => {
        if (down) {
          return { status: 503, body: { message: 'Not available' } }
        }
        booking = CONFIRMED
        return { status: 'SUCCESS' }
      },
    }),
  )
  openApp('/bookings/9', TRAVELER)

  await userEvent.click(await screen.findByRole('button', { name: 'Pay ₹5,350' }))
  expect(await screen.findByText(/do not pay again/)).toBeInTheDocument()
  expect(screen.queryByRole('button', { name: /^Pay/ })).not.toBeInTheDocument()

  down = false
  await userEvent.click(screen.getByRole('button', { name: 'Check again' }))
  expect(await screen.findByRole('heading', { name: 'Your trip is booked' })).toBeInTheDocument()
})

test('a seat that somebody else took leads back to the seat map', async () => {
  stubGateway(
    answers({ 'POST /api/bookings': { status: 409, body: { message: 'Someone else is booking seat 4A' } } }),
  )
  openApp('/book?departure=7&travelers=1&cabin=ECONOMY', TRAVELER)

  await fillInUntilReview()
  await userEvent.click(await screen.findByRole('button', { name: 'Pay ₹5,350' }))
  expect(await screen.findByText('Someone else is booking seat 4A')).toBeInTheDocument()
  await userEvent.click(screen.getByRole('button', { name: 'Look at the seats again' }))
  expect(await screen.findByRole('heading', { name: 'Choose your seats' })).toBeInTheDocument()
  await waitFor(() => expect(screen.getByRole('button', { name: 'Continue to meals and extras' })).toBeDisabled())
})

test('a late payment is explained as a refund', async () => {
  stubGateway(answers({ 'GET /api/bookings/9': { ...PENDING, status: 'EXPIRED', refundDue: true } }))
  openApp('/bookings/9', TRAVELER)
  expect(await screen.findByRole('heading', { name: 'You get your money back' })).toBeInTheDocument()
  expect(screen.queryByRole('button', { name: /^Pay/ })).not.toBeInTheDocument()
})

test('my bookings lists trips with their state and filters them', async () => {
  const summary = { ...PENDING, passengerCount: 1 }
  const requests = stubGateway({
    'GET /api/bookings': ({ searchParams }) =>
      pageOf(searchParams.get('status') ? [] : [{ ...summary, id: 1, status: 'CONFIRMED' }, summary]),
  })
  openApp('/bookings', TRAVELER)

  expect(await screen.findByRole('link', { name: /Delhi to Mumbai.*Booked/ })).toHaveAttribute('href', '/bookings/1')
  expect(screen.getByRole('link', { name: /Not paid/ })).toBeInTheDocument()
  await userEvent.selectOptions(screen.getByLabelText('Which bookings'), 'Cancelled')
  expect(await screen.findByText('No bookings of this kind')).toBeInTheDocument()
  expect(requests.at(-1).url.searchParams.get('status')).toBe('CANCELLED')
})
