import { Link } from 'react-router'

import { Button } from '@/components/ui/Button'
import { clock, daysLater, duration, flightNumber, money, plural } from '@/lib/format'

import { FareDetails } from './FareDetails'

/** One end of the route: time, code and city. */
function Stop({ time, airport, later = 0, className }) {
  return (
    <div className={className}>
      <p className="font-data text-[1.625rem] leading-none font-bold">
        {clock(time)}
        {later !== 0 && (
          <span className="text-muted ml-1.5 align-super font-sans text-sm font-normal">
            {later > 0 ? '+' : '−'}
            {plural(Math.abs(later), 'day')}
          </span>
        )}
      </p>
      <p className="text-muted mt-2 leading-snug">
        <span className="font-data text-ink font-bold">{airport.iataCode}</span> {airport.city.name}
      </p>
    </div>
  )
}

export function FlightCard({ flight, travelers, cabin }) {
  const { departureAirport: from, arrivalAirport: to, lowestFare: fare, availableSeats: free } = flight
  return (
    <article className="border-line bg-page grid gap-x-8 gap-y-5 rounded-lg border p-5 sm:grid-cols-[minmax(0,1fr)_auto] sm:items-center">
      <div>
        <h3 className="text-[1.0625rem] leading-snug">
          {flight.airline.name}{' '}
          <span className="font-data text-muted text-[0.9375rem] font-normal">{flightNumber(flight.flightNumber)}</span>
        </h3>
        <div className="mt-4 grid grid-cols-[auto_minmax(2rem,1fr)_auto] gap-x-4 sm:gap-x-6">
          <Stop time={flight.departureTime} airport={from} className="sm:w-32" />
          <div className="text-muted text-center text-[0.9375rem] leading-none">
            <span className="flex h-6.5 items-center" aria-hidden>
              <span className="bg-sky size-2 rounded-full" />
              <span className="bg-sky h-0.5 flex-1" />
              <span className="bg-signal size-2 rounded-full" />
            </span>
            <span className="mt-1 block leading-snug">{duration(flight.durationMinutes)}</span>
          </div>
          <Stop
            time={flight.arrivalTime}
            airport={to}
            later={daysLater(flight.departureTime, flight.arrivalTime)}
            className="text-right sm:w-40 sm:text-left"
          />
        </div>
      </div>
      <div className="border-line flex items-end justify-between gap-4 border-t pt-4 sm:block sm:w-44 sm:border-t-0 sm:border-l sm:pt-0 sm:pl-8">
        {fare ? (
          <div>
            <p className="font-data text-[1.375rem] leading-tight font-bold">
              {money(fare.totalPrice * travelers, fare.currency)}
            </p>
            <p className="text-muted mt-1 text-[0.9375rem] leading-snug">
              {travelers === 1 ? 'for 1 traveler' : `for ${travelers} travelers`}
            </p>
          </div>
        ) : (
          <p className="text-muted">The price is not available right now.</p>
        )}
        <div className="flex flex-col items-end gap-2 sm:mt-3 sm:items-start">
          {free > 0 && free <= 9 && <p className="text-signal leading-snug font-bold">Only {plural(free, 'seat')} left</p>}
          {fare && (
            <Button asChild>
              <Link
                to={`/book?${new URLSearchParams({ departure: flight.id, travelers, cabin })}`}
                aria-label={`Book ${flight.airline.name} ${flightNumber(flight.flightNumber)}`}
              >
                Book
              </Link>
            </Button>
          )}
        </div>
      </div>
      {fare && <FareDetails flight={flight} />}
    </article>
  )
}
