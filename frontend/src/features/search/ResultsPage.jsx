import { useState } from 'react'
import { useSearchParams } from 'react-router'

import { Button } from '@/components/ui/Button'
import { PageMessage } from '@/components/ui/PageMessage'
import { cn } from '@/lib/cn'
import { useTitle } from '@/lib/useTitle'

import { Results } from './Results'
import { useAirportsQuery } from './searchApi'
import { SearchForm } from './SearchForm'
import { readTrip, tripPath } from './trip'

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
        {/* the key starts every new trip fresh, while a filter keeps the old flights until the new ones are there */}
        {complete && <Results key={tripPath(trip)} trip={trip} from={from} to={to} />}
        {!complete && airportsLoaded && (
          <PageMessage title="Where do you want to go?">
            Choose a start, a destination and a date above to see all flights.
          </PageMessage>
        )}
      </div>
    </>
  )
}
