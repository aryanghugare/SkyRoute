import { Download } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'

import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { CABINS } from '@/features/search/trip'
import { errorMessage } from '@/lib/errors'
import { calendarDate, moment, money } from '@/lib/format'
import { useTitle } from '@/lib/useTitle'

import { useBookingHistoryQuery, useBookingQuery, useCancelBookingMutation } from './bookingApi'
import { useCheckout } from './checkout'
import { downloadTicket } from './eTicket'
import { FareFacts } from './FareFacts'
import { statusOf } from './status'
import { PriceLines, TripLine } from './TripSummary'

/** One booking for its whole life: paying, waiting for the tickets, the tickets, or why there are none. */
export function BookingPage() {
  const { id } = useParams()
  // Kept in the browser history, so a reload does not forget that the traveler has paid.
  const { state } = useLocation()
  const payment = state?.payment
  const [settled, setSettled] = useState(false)
  // The tickets are issued a moment after the payment, so ask until they are there.
  const { data: booking, error, refetch } = useBookingQuery(id, {
    pollingInterval: payment?.status === 'paid' && !settled ? 1500 : 0,
    refetchOnMountOrArgChange: true,
  })
  const done = Boolean(booking && (booking.status === 'CONFIRMED' || booking.refundDue))
  if (done !== settled) {
    setSettled(done)
  }
  useTitle(booking ? `Booking ${booking.reference}` : 'Your booking')

  if (error && !booking) {
    return (
      <div className="wrap">
        <PageMessage
          title={error.status === 404 ? 'This booking cannot be found' : 'Your booking could not be loaded'}
          action={
            error.status === 404 ? (
              <Button asChild>
                <Link to="/">Search flights</Link>
              </Button>
            ) : (
              <Button onClick={refetch}>Try again</Button>
            )
          }
        >
          {error.status === 404 ? 'It may belong to another account.' : errorMessage(error)}
        </PageMessage>
      </div>
    )
  }
  if (!booking) {
    return (
      <div className="wrap py-10" aria-busy>
        <div className="bg-panel h-96 animate-pulse rounded-lg" />
      </div>
    )
  }
  return <Booking booking={booking} payment={payment} />
}

function Booking({ booking, payment }) {
  const { flight, fare, passengers, items } = booking
  const waiting = payment?.status === 'paid' && booking.status !== 'CONFIRMED' && !booking.refundDue
  const unverified = payment?.status === 'unverified' && booking.status !== 'CONFIRMED' && !booking.refundDue
  const price = {
    currency: booking.currency,
    total: booking.totalAmount,
    lines: [
      { label: `${fare.name} fare`, count: passengers.length, amount: booking.fareTotal },
      ...(booking.seatTotal > 0 ? [{ label: 'Seats', amount: booking.seatTotal }] : []),
      ...items.map(({ name, quantity, unitPrice }) => ({
        label: name,
        count: quantity,
        amount: Math.round(unitPrice * 100 * quantity) / 100,
      })),
    ],
  }
  return (
    <div className="wrap grid gap-x-12 gap-y-8 py-8 lg:grid-cols-[minmax(0,1fr)_20rem] lg:py-12">
      <div>
        <p className="text-muted">
          Booking <span className="font-data text-ink font-bold">{booking.reference}</span>
        </p>
        {waiting && (
          <Head title="Payment received. Issuing your tickets…">
            This usually takes a few seconds. You can close this page: the tickets also come by email.
          </Head>
        )}
        {unverified && <Unverified booking={booking} answer={payment.answer} />}
        {!waiting && !unverified && <Status booking={booking} payment={payment} />}

        <h2 className="mt-10 text-xl">{passengers.length > 1 ? 'Travelers' : 'Traveler'}</h2>
        <ul className="border-line mt-3 border-t">
          {passengers.map((passenger) => (
            <li key={passenger.id} className="border-line flex justify-between gap-6 border-b py-3">
              <div className="min-w-0">
                <p className="font-bold break-words">
                  {passenger.firstName} {passenger.lastName}
                </p>
                <p className="text-muted text-[0.9375rem] leading-snug">
                  {passenger.ticketNumber ? (
                    <>
                      Ticket <span className="font-data">{passenger.ticketNumber}</span>
                    </>
                  ) : (
                    `Born ${calendarDate(passenger.dateOfBirth)}`
                  )}
                  {passenger.wheelchair && ', wheelchair at the airport'}
                </p>
              </div>
              <p className="font-data shrink-0 text-lg font-bold">{passenger.seatNumber}</p>
            </li>
          ))}
        </ul>

        <h2 className="mt-10 text-xl">{fare.name} fare</h2>
        <FareFacts fare={fare} />

        <h2 className="mt-10 text-xl">Contact</h2>
        <p className="mt-2 break-words">
          {booking.contactName}, {booking.contactEmail}, {booking.contactPhone}
        </p>

        <History id={booking.id} />
      </div>
      <aside aria-label="Your trip" className="border-line h-fit rounded-lg border p-5 lg:sticky lg:top-24">
        <TripLine
          from={flight.departureCity}
          to={flight.arrivalCity}
          number={flight.flightNumber}
          airline={flight.airlineName}
          departure={flight.departureTime}
          arrival={flight.arrivalTime}
          minutes={flight.durationMinutes}
        />
        <p className="text-muted mt-1 text-[0.9375rem]">
          {CABINS[booking.cabinClass]}
          {flight.departureTerminal && `, terminal ${flight.departureTerminal}`}
          {flight.departureGate && `, gate ${flight.departureGate}`}
        </p>
        <div className="border-line mt-4 border-t pt-4">
          <PriceLines price={price} />
        </div>
      </aside>
    </div>
  )
}

function SaveTicket({ booking }) {
  const [state, setState] = useState('ready')
  return (
    <>
      <Button
        size="lg"
        className="mt-6 max-sm:w-full"
        busy={state === 'busy'}
        onClick={async () => {
          setState('busy')
          setState(await downloadTicket(booking).then(
            () => 'ready',
            () => 'failed',
          ))
        }}
      >
        <Download className="size-5" aria-hidden />
        Download e-ticket (PDF)
      </Button>
      {state === 'failed' && (
        <Notice tone="error" className="mt-4">
          The PDF could not be made. Check your connection and try again.
        </Notice>
      )}
    </>
  )
}

const EVENTS = {
  CREATED: 'Booking started',
  CONFIRMED: 'Paid, tickets issued',
  PAYMENT_FAILED: 'Payment failed',
  CANCELLED: 'Cancelled',
  EXPIRED: 'Not paid in time',
  REFUND_DUE: 'Paid too late, refund due',
}

/** What happened so far. Left out if it cannot be loaded: the page works without it. */
function History({ id }) {
  const { data: events = [] } = useBookingHistoryQuery(id)
  return (
    events.length > 0 && (
      <>
        <h2 className="mt-10 text-xl">What happened so far</h2>
        <ol className="mt-3 flex flex-col gap-2">
          {events.map(({ id: eventId, action, createdAt }) => (
            <li key={eventId} className="flex flex-wrap justify-between gap-x-6">
              {EVENTS[action] ?? action}
              <time dateTime={createdAt} className="text-muted">
                {moment(createdAt)}
              </time>
            </li>
          ))}
        </ol>
      </>
    )
  )
}

function Head({ title, children }) {
  return (
    <div role="status">
      <h1 className="mt-2 text-3xl sm:text-4xl">{title}</h1>
      <div className="mt-3 max-w-prose">{children}</div>
    </div>
  )
}

function Status({ booking, payment }) {
  const now = useNow(booking.status === 'PENDING')
  const secondsLeft = Math.max(0, Math.ceil((new Date(booking.expiresAt) - now) / 1000))
  const { title, text } = statusOf(booking, secondsLeft)
  if (booking.status === 'PENDING' && secondsLeft > 0) {
    return <PayNow booking={booking} payment={payment} secondsLeft={secondsLeft} />
  }
  return (
    <>
      <Head title={title}>{text}</Head>
      {(booking.status === 'CONFIRMED' || booking.status === 'COMPLETED') && <SaveTicket booking={booking} />}
      {booking.status !== 'CONFIRMED' && booking.status !== 'COMPLETED' && (
        <Button asChild className="mt-5">
          <Link to="/">Search flights</Link>
        </Button>
      )}
    </>
  )
}

/** The current time, every second while it matters. */
function useNow(running) {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    if (running) {
      const timer = setInterval(() => setNow(Date.now()), 1000)
      return () => clearInterval(timer)
    }
  }, [running])
  return now
}

function PayNow({ booking, payment, secondsLeft }) {
  const navigate = useNavigate()
  const { pay } = useCheckout()
  const [cancel, cancelling] = useCancelBookingMutation()
  const { refetch } = useBookingQuery(String(booking.id))
  const [paying, setPaying] = useState(false)

  async function payNow() {
    setPaying(true)
    const result = await pay(booking)
    setPaying(false)
    navigate('.', { replace: true, state: { payment: result } })
    if (result.status === 'failed') {
      refetch()
    }
  }

  const minutes = Math.floor(secondsLeft / 60)
  return (
    <>
      <h1 className="mt-2 text-3xl sm:text-4xl">Pay to get your tickets</h1>
      <p className="mt-3 max-w-prose">
        {booking.passengers.length > 1 ? 'Your seats are' : 'Your seat is'} kept for{' '}
        <span className="font-data font-bold" role="timer">
          {minutes}:{String(secondsLeft % 60).padStart(2, '0')}
        </span>{' '}
        more {minutes > 0 ? 'minutes' : 'seconds'}. After that anyone can book {booking.passengers.length > 1 ? 'them' : 'it'}.
      </p>
      {payment?.status === 'closed' && (
        <Notice className="mt-5">The payment window was closed before you paid. Nothing was charged.</Notice>
      )}
      {payment?.status === 'failed' && (
        <Notice tone="error" className="mt-5">
          {payment.message}
        </Notice>
      )}
      {cancelling.error && (
        <Notice tone="error" className="mt-5">
          {errorMessage(cancelling.error)}
        </Notice>
      )}
      <div className="mt-6 flex flex-wrap gap-3">
        <Button size="lg" className="max-sm:w-full" busy={paying} onClick={payNow}>
          Pay {money(booking.totalAmount, booking.currency)}
        </Button>
        <Button
          size="lg"
          variant="secondary"
          className="max-sm:w-full"
          disabled={paying}
          busy={cancelling.isLoading}
          onClick={() => cancel(booking.id)}
        >
          Cancel booking
        </Button>
      </div>
    </>
  )
}

/** Paid, but the answer of Razorpay did not reach SkyRoute. It must never look as if paying again is needed. */
function Unverified({ booking, answer }) {
  const navigate = useNavigate()
  const { confirm } = useCheckout()
  const [checking, setChecking] = useState(false)
  return (
    <>
      <h1 className="mt-2 text-3xl sm:text-4xl">Your payment is not confirmed yet</h1>
      <Notice tone="error" className="mt-5">
        <p>
          Razorpay took your payment (<span className="font-data">{answer.razorpay_payment_id}</span>), but SkyRoute could
          not check it. Please do not pay again.
        </p>
        <Button
          variant="secondary"
          className="mt-3"
          busy={checking}
          onClick={async () => {
            setChecking(true)
            const result = await confirm(booking, answer)
            setChecking(false)
            navigate('.', { replace: true, state: { payment: result } })
          }}
        >
          Check again
        </Button>
      </Notice>
    </>
  )
}
