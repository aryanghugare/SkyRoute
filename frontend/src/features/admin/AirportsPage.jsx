import { useState } from 'react'
import { Link } from 'react-router'

import { Button } from '@/components/ui/Button'
import { Confirm } from '@/components/ui/Confirm'
import { controlStyle } from '@/components/ui/Field'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { useAirportsQuery } from '@/features/search/searchApi'
import { errorMessage } from '@/lib/errors'
import { plural } from '@/lib/format'

import { useDeleteAirportMutation } from './adminApi'

/** The airports flights can leave from and land at. */
export function AirportsPage() {
  const { data: airports, error, isLoading, refetch } = useAirportsQuery()
  const [typed, setTyped] = useState('')
  const wanted = typed.trim().toLowerCase()
  const shown = (airports ?? []).filter((airport) =>
    [airport.iataCode, airport.name, airport.city.name, airport.city.countryName].some((text) =>
      text.toLowerCase().includes(wanted),
    ),
  )
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-3xl sm:text-4xl">Airports</h1>
        <Button asChild>
          <Link to="/admin/airports/new">Add airport</Link>
        </Button>
      </div>
      <label className="mt-6 flex max-w-xs flex-col gap-1.5 font-bold">
        Code, name, city or country
        <input
          type="search"
          value={typed}
          className={`${controlStyle} font-normal`}
          onChange={({ target }) => setTyped(target.value)}
        />
      </label>
      <div className="mt-8" aria-busy={isLoading}>
        {error && (
          <Notice tone="error">
            <p>{errorMessage(error)}</p>
            <Button variant="secondary" className="mt-3" onClick={refetch}>
              Try again
            </Button>
          </Notice>
        )}
        {isLoading && <div className="bg-panel h-64 animate-pulse rounded-lg" />}
        {airports && shown.length === 0 && (
          <PageMessage title={wanted ? 'No airport matches' : 'No airports yet'} className="py-4">
            {wanted ? 'Try another code, name or city.' : 'Add a city first, then its airport.'}
          </PageMessage>
        )}
        {shown.length > 0 && (
          <>
            <p className="text-muted mb-2 text-[0.9375rem]" role="status">
              {plural(shown.length, 'airport')}
            </p>
            <ul className="border-line border-t">
              {shown.map((airport) => (
                <Row key={airport.id} airport={airport} />
              ))}
            </ul>
          </>
        )}
      </div>
    </>
  )
}

function Row({ airport }) {
  const [remove, { error, isLoading }] = useDeleteAirportMutation()
  return (
    <li className="border-line grid grid-cols-[3.5rem_minmax(0,1fr)_auto] items-center gap-x-4 gap-y-1 border-b py-3 sm:gap-x-6">
      <span className="font-data font-bold">{airport.iataCode}</span>
      <span className="leading-snug">
        <span className="font-bold">{airport.name}</span>
        <span className="text-muted block text-[0.9375rem]">
          {airport.city.name}, {airport.city.countryName}. Clock: {airport.timeZone}
        </span>
      </span>
      <span className="flex gap-2 max-sm:col-span-3">
        <Button asChild variant="secondary" className="h-10 px-4">
          <Link to={`/admin/airports/${airport.id}`} aria-label={`Edit ${airport.iataCode}`}>
            Edit
          </Link>
        </Button>
        <Confirm
          title={`Delete ${airport.name} (${airport.iataCode})?`}
          text="Airlines can no longer plan flights to or from it. Flights that use it already keep it."
          confirmLabel="Delete"
          cancelLabel="Keep it"
          busy={isLoading}
          error={error}
          onConfirm={() => remove(airport.id)}
        >
          <Button variant="quiet" className="h-10 px-4" aria-label={`Delete ${airport.iataCode}`}>
            Delete
          </Button>
        </Confirm>
      </span>
    </li>
  )
}
