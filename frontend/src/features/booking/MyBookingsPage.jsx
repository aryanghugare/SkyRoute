import { Link, useSearchParams } from 'react-router'

import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { Pages } from '@/components/ui/Pages'
import { Select } from '@/components/ui/SelectField'
import { cn } from '@/lib/cn'
import { errorMessage } from '@/lib/errors'
import { clock, day, flightNumber, money, plural } from '@/lib/format'
import { useTitle } from '@/lib/useTitle'

import { useMyBookingsQuery } from './bookingApi'
import { statusOf } from './status'

const FILTERS = {
  '': 'All bookings',
  CONFIRMED: 'Booked',
  PENDING: 'Not paid yet',
  CANCELLED: 'Cancelled',
  EXPIRED: 'Expired',
}

const TONES = {
  good: 'bg-good-soft text-good',
  todo: 'bg-sky-soft text-sky-deep',
  quiet: 'bg-panel text-muted',
  bad: 'bg-danger-soft text-danger',
}

export function MyBookingsPage() {
  useTitle('My bookings')
  const [params, setParams] = useSearchParams()
  const status = Object.hasOwn(FILTERS, params.get('status') ?? '') ? (params.get('status') ?? '') : ''
  const page = Math.max(1, Math.trunc(Number(params.get('page'))) || 1)
  const { data, error, isFetching, refetch } = useMyBookingsQuery(
    { status: status || undefined, page: page - 1, size: 10 },
    { refetchOnMountOrArgChange: true },
  )
  const open = (changes) =>
    setParams(Object.fromEntries(Object.entries({ status, page, ...changes }).filter(([, value]) => value && value !== 1)))
  const bookings = data?.content ?? []
  return (
    <div className="wrap max-w-4xl py-10 sm:py-14">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <h1 className="text-3xl sm:text-4xl">My bookings</h1>
        <div className="w-full sm:w-56">
          <Select
            aria-label="Which bookings"
            value={status}
            onChange={({ target }) => open({ status: target.value, page: 1 })}
          >
            {Object.entries(FILTERS).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </Select>
        </div>
      </div>
      <div className="mt-8" aria-busy={isFetching}>
        {error && !isFetching && (
          <Notice tone="error">
            <p>{errorMessage(error)}</p>
            <Button variant="secondary" className="mt-3" onClick={refetch}>
              Try again
            </Button>
          </Notice>
        )}
        {!data && isFetching && <div className="bg-panel h-80 animate-pulse rounded-lg" />}
        {!error && data && bookings.length === 0 && !isFetching && (
          <PageMessage
            title={status ? 'No bookings of this kind' : 'No trips yet'}
            className="py-4"
            action={
              status ? (
                <Button variant="secondary" onClick={() => open({ status: '', page: 1 })}>
                  Show all bookings
                </Button>
              ) : (
                <Button asChild>
                  <Link to="/">Search flights</Link>
                </Button>
              )
            }
          >
            {status ? 'Your other bookings are in the full list.' : 'Everything you book shows up here, with its tickets.'}
          </PageMessage>
        )}
        {!error && bookings.length > 0 && (
          <ul className={cn('border-line border-t transition-opacity', isFetching && 'opacity-60')}>
            {bookings.map((booking) => (
              <Row key={booking.id} booking={booking} />
            ))}
          </ul>
        )}
        {!error && data?.totalPages > 1 && (
          <Pages page={page} last={data.totalPages} onChange={(next) => open({ page: next })} />
        )}
      </div>
    </div>
  )
}

function Row({ booking }) {
  const { flight } = booking
  const { label, tone } = statusOf(booking)
  return (
    <li className="border-line border-b">
      <Link
        to={`/bookings/${booking.id}`}
        className="hover:bg-panel -mx-3 grid gap-x-6 gap-y-2 rounded-md px-3 py-5 sm:grid-cols-[minmax(0,1fr)_auto]"
      >
        <span>
          <span className="block text-lg leading-snug font-extrabold">
            {flight.departureCity} to {flight.arrivalCity}
          </span>
          <span className="mt-1 block leading-snug">
            {day(flight.departureTime)}, <span className="font-data">{clock(flight.departureTime)}</span>
          </span>
          <span className="text-muted mt-1 block text-[0.9375rem] leading-snug">
            {flight.airlineName} <span className="font-data">{flightNumber(flight.flightNumber)}</span>,{' '}
            {plural(booking.passengerCount, 'traveler')}, booking <span className="font-data">{booking.reference}</span>
          </span>
        </span>
        <span className="flex items-center justify-between gap-4 sm:flex-col sm:items-end sm:justify-center sm:gap-2">
          <span className={cn('rounded-full px-3 py-0.5 text-[0.9375rem] font-bold', TONES[tone])}>{label}</span>
          <span className="font-data font-bold">{money(booking.totalAmount, booking.currency)}</span>
        </span>
      </Link>
    </li>
  )
}
