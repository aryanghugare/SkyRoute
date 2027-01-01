import { Check } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { useSelector } from 'react-redux'
import { Link, useNavigate, useSearchParams } from 'react-router'

import { selectUser } from '@/app/session'
import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { CABINS, readTrip } from '@/features/search/trip'
import { cn } from '@/lib/cn'
import { errorMessage } from '@/lib/errors'
import { zonedTime } from '@/lib/format'
import { useTitle } from '@/lib/useTitle'

import {
  useCreateBookingMutation,
  useDepartureQuery,
  useExtrasQuery,
  useFaresQuery,
  useMealsQuery,
  useSeatsQuery,
} from './bookingApi'
import { useCheckout } from './checkout'
import { newDraft, openStep, priceOf, STEPS, toRequest } from './draft'
import { ExtrasStep } from './ExtrasStep'
import { ReviewStep } from './ReviewStep'
import { SeatsStep } from './SeatsStep'
import { TravelersStep } from './TravelersStep'
import { PriceLines, TripLine } from './TripSummary'

/** Loads everything about one departure, then lets the traveler go through the steps. */
export function BookPage() {
  useTitle('Book a flight')
  const [params] = useSearchParams()
  const { cabin, travelers } = readTrip(params)
  const departureId = Number(params.get('departure')) || 0

  const departure = useDepartureQuery(departureId, { skip: !departureId })
  const flightId = departure.data?.flightId
  const fares = useFaresQuery({ flightId, cabin }, { skip: !flightId })
  const seats = useSeatsQuery({ departureId, cabin }, { skip: !departureId })
  const meals = useMealsQuery(flightId, { skip: !flightId })
  const extras = useExtrasQuery({ flightId, cabin }, { skip: !flightId })

  // Meals and extras are nice to have: a booking works without them.
  const needed = [departure, fares, seats]
  const failed = needed.find(({ error }) => error)
  if (!departureId || failed?.error.status === 404) {
    return (
      <Missing title="This flight cannot be found">It may no longer be on sale. Search again to see what is.</Missing>
    )
  }
  if (failed) {
    return (
      <div className="wrap py-10">
        <Notice tone="error">
          <p>{errorMessage(failed.error)}</p>
          <Button
            variant="secondary"
            className="mt-3"
            onClick={() => needed.filter(({ error }) => error).forEach(({ refetch }) => refetch())}
          >
            Try again
          </Button>
        </Notice>
      </div>
    )
  }
  if (needed.some(({ data }) => !data) || meals.isLoading || extras.isLoading) {
    return (
      <div className="wrap grid gap-8 py-10 lg:grid-cols-[minmax(0,1fr)_20rem]" aria-busy>
        <div className="bg-panel h-96 animate-pulse rounded-lg" />
        <div className="bg-panel h-64 animate-pulse rounded-lg" />
      </div>
    )
  }
  const free = seats.data.filter(({ status }) => status === 'AVAILABLE').length
  if (!fares.data.length || free < travelers) {
    return (
      <Missing title="Not enough seats left">
        {CABINS[cabin]} on this flight has {free === 0 ? 'no free seats' : `only ${free} free`} now. Try another flight or
        cabin.
      </Missing>
    )
  }
  return (
    <Steps
      key={`${departureId} ${cabin} ${travelers}`}
      count={travelers}
      cabin={cabin}
      departure={departure.data}
      fares={fares.data}
      seats={seats.data}
      onReload={() => [departure, fares, seats, meals, extras].forEach(({ refetch }) => refetch())}
      meals={meals.data ?? []}
      extras={extras.data ?? []}
    />
  )
}

function Missing({ title, children }) {
  return (
    <div className="wrap">
      <PageMessage
        title={title}
        action={
          <Button asChild>
            <Link to="/">Search flights</Link>
          </Button>
        }
      >
        {children}
      </PageMessage>
    </div>
  )
}

function Steps({ count, cabin, departure, fares, seats, meals, extras, onReload }) {
  const user = useSelector(selectUser)
  const [params, setParams] = useSearchParams()
  const [draft, setDraft] = useState(() => newDraft(count, user))
  const [openedAt] = useState(() => Date.now())
  const change = (changes) => setDraft((current) => ({ ...current, ...changes }))

  const step = openStep(params.get('step'), draft)
  const goTo = (id) =>
    setParams((current) => {
      current.set('step', id)
      return current
    })

  // A new step replaces the page, so the focus goes to its heading, like after a page load.
  const heading = useRef(null)
  const shown = useRef(step)
  useEffect(() => {
    if (shown.current !== step) {
      shown.current = step
      heading.current.focus({ preventScroll: true })
    }
  }, [step])

  const { departureAirport: from, arrivalAirport: to } = departure
  const fare = fares.find(({ id }) => id === draft.fareId) ?? fares[0]
  const hoursLeft = (zonedTime(departure.departureTime, from.timeZone) - openedAt) / 3_600_000
  const orderable = meals.filter(({ advanceBookingHours: hours }) => !hours || hours < hoursLeft)
  const price = priceOf({ fare, draft, seats, meals: orderable, extras })

  const navigate = useNavigate()
  const [createBooking, { error }] = useCreateBookingMutation()
  const { pay } = useCheckout()
  const [busy, setBusy] = useState(false)

  async function bookAndPay() {
    setBusy(true)
    const { data: booking } = await createBooking(toRequest({ departureId: departure.id, fare, draft, price }))
    if (booking) {
      const payment = await pay(booking)
      // Replaces this page: going back must not lead to a form that books the same seats again.
      navigate(`/bookings/${booking.id}`, { replace: true, state: { payment } })
    } else {
      setBusy(false)
    }
  }

  function lookAtSeatsAgain() {
    change({ seatIds: draft.seatIds.map(() => null) })
    onReload()
    goTo('seats')
  }

  return (
    <div className="wrap grid gap-x-12 gap-y-8 py-8 lg:grid-cols-[minmax(0,1fr)_20rem] lg:py-10">
      <div>
        <Progress step={step} draft={draft} onOpen={goTo} />
        <h1 ref={heading} tabIndex={-1} className="mt-8 mb-6 text-3xl outline-none">
          {['Who is traveling?', 'Choose your seats', 'Meals and extras', 'Check and pay'][step]}
        </h1>
        {step === 0 && (
          <TravelersStep
            draft={draft}
            fares={fares}
            fareId={fare.id}
            onFare={(fareId) => change({ fareId })}
            international={from.city.countryName !== to.city.countryName}
            onDone={(values) => {
              change({ ...values, travelersDone: true })
              goTo('seats')
            }}
          />
        )}
        {step === 1 && (
          <SeatsStep
            draft={draft}
            seats={seats}
            currency={fare.currency}
            onChange={change}
            onDone={() => goTo('extras')}
          />
        )}
        {step === 2 && (
          <ExtrasStep draft={draft} meals={orderable} extras={extras} currency={fare.currency} onChange={change}>
            <Button size="lg" className="self-start max-sm:w-full" onClick={() => goTo('review')}>
              Continue to review
            </Button>
          </ExtrasStep>
        )}
        {step === 3 && (
          <ReviewStep
            draft={draft}
            fare={fare}
            seats={seats}
            meals={orderable}
            price={price}
            busy={busy}
            error={error}
            onEdit={goTo}
            onSeats={lookAtSeatsAgain}
            onPay={bookAndPay}
          />
        )}
      </div>
      <aside aria-label="Your trip" className="border-line h-fit rounded-lg border p-5 lg:sticky lg:top-24">
        <TripLine
          from={from.city.name}
          to={to.city.name}
          number={departure.flightNumber}
          airline={departure.airline.name}
          departure={departure.departureTime}
          arrival={departure.arrivalTime}
          minutes={departure.durationMinutes}
        />
        <p className="text-muted mt-1 text-[0.9375rem]">{CABINS[cabin]}</p>
        <div className="border-line mt-4 border-t pt-4">
          <PriceLines price={price} />
        </div>
      </aside>
    </div>
  )
}

/** Finished steps can be opened again. */
function Progress({ step, draft, onOpen }) {
  return (
    <ol className="flex" aria-label="Steps">
      {STEPS.map(({ id, label }, index) => {
        const reachable = openStep(id, draft) === index
        const done = index < step
        return (
          <li key={id} className="relative flex-1">
            {index > 0 && (
              <span
                className={cn('absolute top-4 right-1/2 left-[-50%] h-0.5', index <= step ? 'bg-sky' : 'bg-line')}
                aria-hidden
              />
            )}
            <button
              type="button"
              disabled={!reachable}
              aria-current={index === step ? 'step' : undefined}
              onClick={() => onOpen(id)}
              className="relative z-10 flex w-full flex-col items-center gap-1.5"
            >
              <span
                className={cn(
                  'font-data flex size-8 items-center justify-center rounded-full border-2 text-sm font-bold',
                  index <= step ? 'border-sky bg-sky text-on-sky' : 'border-line bg-page text-muted',
                )}
              >
                {done ? <Check className="size-4" aria-hidden /> : index + 1}
              </span>
              <span
                className={cn(
                  'text-[0.9375rem] leading-tight',
                  index === step ? 'font-bold' : 'text-muted max-sm:sr-only',
                )}
              >
                {label}
              </span>
            </button>
          </li>
        )
      })}
    </ol>
  )
}
