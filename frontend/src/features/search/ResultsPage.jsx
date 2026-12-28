import { useState } from 'react'
import { useSearchParams } from 'react-router'

import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { cn } from '@/lib/cn'
import { errorMessage } from '@/lib/errors'
import { day, plural } from '@/lib/format'
import { useTitle } from '@/lib/useTitle'

import { FlightCard } from './FlightCard'
import { useAirportsQuery, useSearchFlightsQuery } from './searchApi'
import { SearchForm } from './SearchForm'
import { CABINS, readTrip } from './trip'

export function ResultsPage() {
  const [params] = useSearchParams()
  const trip = readTrip(params)
  // On a phone the form is folded away. A new search has a new address, which folds it again.
  const address = params.toString()
  const [editingOf, setEditingOf] = useState(null)
  const editing = editingOf === address
  const { data: airports = [], isSuccess: airportsLoaded } = useAirportsQuery()
  const from = airports.find((airport) => airport.iataCode === trip.from)
  const to = airports.find((airport) => airport.iataCode === trip.to)
  const complete = from && to && from !== to && trip.date
  useTitle(complete ? `${from.city.name} to ${to.city.name}` : 'Search flights')
  return (
    <>
      <div className="bg-sky-deep text-white">
        <div className="wrap py-4 sm:py-6">
          {complete && (
            <div className="flex items-center justify-between gap-4 sm:hidden">
              <p className="font-data font-bold">
                {trip.from} to {trip.to}
              </p>
              <Button variant="secondary" aria-expanded={editing} onClick={() => setEditingOf(editing ? null : address)}>
                {editing ? 'Close' : 'Change search'}
              </Button>
            </div>
          )}
          <div className={cn(complete && !editing && 'max-sm:hidden', complete && 'max-sm:mt-4')}>
            <SearchForm trip={trip} />
          </div>
        </div>
      </div>
      <div className="wrap py-8">
        {complete && <Results trip={trip} from={from} to={to} />}
        {!complete && airportsLoaded && (
          <PageMessage title="Where do you want to go?">
            Choose a start, a destination and a date above to see all flights.
          </PageMessage>
        )}
      </div>
    </>
  )
}

function Results({ trip, from, to }) {
  const { data, error, isFetching, refetch } = useSearchFlightsQuery({
    departureAirportId: from.id,
    arrivalAirportId: to.id,
    date: trip.date,
    passengers: trip.travelers,
    cabinClass: trip.cabin,
  })
  return (
    <section aria-busy={isFetching}>
      <h1 className="text-3xl">
        {from.city.name} to {to.city.name}
      </h1>
      <p className="text-muted mt-2" role="status">
        {day(trip.date)}, {plural(trip.travelers, 'traveler')}, {CABINS[trip.cabin]}
        {data && !isFetching && !error && `: ${plural(data.totalElements, 'flight')}`}
      </p>
      <div className="mt-6 flex flex-col gap-4">
        {error && !isFetching && (
          <Notice tone="error">
            <p>{errorMessage(error)}</p>
            <Button variant="secondary" className="mt-3" onClick={refetch}>
              Try again
            </Button>
          </Notice>
        )}
        {isFetching && <CardSkeletons />}
        {!isFetching && !error && data?.content.length === 0 && (
          <PageMessage title="No flights on this day" className="py-6">
            Nothing with {plural(trip.travelers, 'free seat')} in {CABINS[trip.cabin].toLowerCase()} from {from.city.name}{' '}
            to {to.city.name}. Try another day or cabin.
          </PageMessage>
        )}
        {!isFetching &&
          !error &&
          data?.content.map((flight) => <FlightCard key={flight.id} flight={flight} travelers={trip.travelers} />)}
      </div>
    </section>
  )
}

function CardSkeletons() {
  return Array.from({ length: 4 }, (_, index) => (
    <div key={index} className="bg-panel h-52 animate-pulse rounded-lg sm:h-37" aria-hidden />
  ))
}
