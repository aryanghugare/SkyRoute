import { useState } from 'react'
import { Link, useOutletContext } from 'react-router'

import { Badge } from '@/components/ui/Badge'
import { BarChart } from '@/components/ui/BarChart'
import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { errorMessage } from '@/lib/errors'
import { calendarDay, clock, count, day, flightNumber, plural, shortDay } from '@/lib/format'

import { useAircraftQuery, useDeparturesAheadQuery, useRouteCountQuery } from './airlineApi'
import { factsOf } from './AirlineStatus'
import { DEPARTURE_STATUS } from './labels'

const DAYS = 7

const seatsSold = (departure) => (departure.totalSeats ?? 0) - (departure.availableSeats ?? 0)
const sum = (list, amount) => list.reduce((total, item) => total + amount(item), 0)

/** How the airline is doing in the week ahead. */
export function Overview() {
  const airline = useOutletContext()
  const [days] = useState(() => Array.from({ length: DAYS }, (_, index) => calendarDay(index)))
  const aircraft = useAircraftQuery()
  const routes = useRouteCountQuery()
  const ahead = useDeparturesAheadQuery(days)
  const error = aircraft.error ?? routes.error ?? ahead.error

  const perDay = (ahead.data ?? []).map(({ date, departures }) => {
    const flying = departures.filter(({ status }) => status !== 'CANCELLED')
    return {
      date,
      label: shortDay(date),
      departures: flying.length,
      total: sum(flying, (departure) => departure.totalSeats ?? 0),
      value: sum(flying, seatsSold),
    }
  })
  const departures = sum(perDay, (one) => one.departures)
  const seats = sum(perDay, (one) => one.total)
  const sold = sum(perDay, (one) => one.value)
  const inService = aircraft.data?.filter(({ status }) => status === 'ACTIVE').length
  const next = (ahead.data ?? [])
    .flatMap((one) => one.departures)
    .filter(({ status, departureTime }) => status !== 'CANCELLED' && departureTime >= localNow())
    .slice(0, 5)

  return (
    <>
      <h1 className="text-3xl sm:text-4xl">Overview</h1>
      {error && (
        <Notice tone="error" className="mt-6">
          <p>{errorMessage(error)}</p>
          <Button
            variant="secondary"
            className="mt-3"
            onClick={() => [aircraft, routes, ahead].forEach((query) => query.refetch())}
          >
            Try again
          </Button>
        </Notice>
      )}
      <dl className="mt-6 grid grid-cols-2 gap-4 lg:grid-cols-4" aria-busy={ahead.isLoading}>
        <Tile
          label="Aircraft in service"
          value={inService}
          note={aircraft.data && `of ${aircraft.data.length} in the fleet`}
        />
        <Tile label="Routes" value={routes.data} note="flights you can schedule" />
        <Tile label="Departures" value={ahead.data && departures} note={`in the next ${DAYS} days`} />
        <Tile
          label="Seats sold"
          value={ahead.data && sold}
          note={ahead.data && (seats ? `of ${count(seats)}, ${Math.round((sold / seats) * 100)}%` : 'no seats on sale')}
        />
      </dl>

      <div className="mt-10 grid gap-x-12 gap-y-10 lg:grid-cols-2">
        <section aria-labelledby="sold-title">
          <div className="flex flex-wrap items-baseline justify-between gap-x-6 gap-y-1">
            <h2 id="sold-title" className="text-xl">
              Seats sold, next {DAYS} days
            </h2>
            <p className="text-muted flex gap-4 text-[0.8125rem]" aria-hidden>
              <Key className="bg-sky">Sold</Key>
              <Key className="bg-sky-soft">Free</Key>
            </p>
          </div>
          {ahead.isLoading && <div className="bg-panel mt-3 h-52 animate-pulse rounded-lg" />}
          {ahead.data && departures === 0 && <p className="text-muted mt-3">No departures in the next {DAYS} days.</p>}
          {ahead.data && departures > 0 && (
            <BarChart
              className="mt-3"
              items={perDay}
              describe={(one) =>
                `${day(one.date)}: ${count(one.value)} of ${count(one.total)} seats sold on ${plural(one.departures, 'departure')}`
              }
            />
          )}
        </section>

        <section aria-labelledby="next-title">
          <h2 id="next-title" className="text-xl">
            Next departures
          </h2>
          {ahead.data && next.length === 0 && <p className="text-muted mt-3">Nothing is scheduled to leave.</p>}
          <ul className="border-line mt-3 border-t">
            {next.map((departure) => (
              <li
                key={departure.id}
                className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-4 border-b py-2.5"
              >
                <span className="leading-snug">
                  <span className="font-data font-bold">{flightNumber(departure.flightNumber)}</span>{' '}
                  {departure.departureAirport.iataCode} to {departure.arrivalAirport.iataCode}
                  <span className="text-muted block text-[0.9375rem]">
                    {day(departure.departureTime)}, <span className="font-data">{clock(departure.departureTime)}</span>,{' '}
                    {count(seatsSold(departure))} of {count(departure.totalSeats ?? 0)} sold
                  </span>
                </span>
                <Badge tone={DEPARTURE_STATUS[departure.status].tone}>{DEPARTURE_STATUS[departure.status].label}</Badge>
              </li>
            ))}
          </ul>
        </section>
      </div>

      <section className="mt-10" aria-labelledby="details-title">
        <h2 id="details-title" className="text-xl">
          Airline details
        </h2>
        <dl className="border-line mt-3 grid grid-cols-2 gap-x-6 gap-y-3 border-t pt-3 sm:grid-cols-4">
          {factsOf(airline).map(([label, value]) => (
            <div key={label} className="min-w-0">
              <dt className="text-muted text-[0.9375rem]">{label}</dt>
              <dd className="font-bold break-words">{value}</dd>
            </div>
          ))}
        </dl>
      </section>

      {aircraft.data?.length === 0 && (
        <Notice className="mt-6">
          <p>Add your first aircraft to start scheduling flights.</p>
          <Button asChild variant="secondary" className="mt-3">
            <Link to="/airline/aircraft/new">Add aircraft</Link>
          </Button>
        </Notice>
      )}
    </>
  )
}

/** Departure times are on the clock of the airport; compare them with the clock of this device. */
function localNow() {
  const now = new Date()
  const time = [now.getHours(), now.getMinutes()].map((part) => String(part).padStart(2, '0')).join(':')
  return `${calendarDay()}T${time}`
}

function Tile({ label, value, note }) {
  return (
    <div className="border-line rounded-lg border px-4 py-3">
      <dt className="text-muted text-[0.9375rem]">{label}</dt>
      <dd>
        <span className="font-data block text-2xl leading-tight font-bold">{value === undefined ? '–' : count(value)}</span>
        {note && <span className="text-muted block text-[0.9375rem]">{note}</span>}
      </dd>
    </div>
  )
}

function Key({ className, children }) {
  return (
    <span className="flex items-center gap-1.5">
      <span className={`size-2.5 rounded-xs ${className}`} />
      {children}
    </span>
  )
}
