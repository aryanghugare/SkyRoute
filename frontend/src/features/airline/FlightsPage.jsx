import { Link } from 'react-router'

import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Confirm } from '@/components/ui/Confirm'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { errorMessage } from '@/lib/errors'
import { flightNumber } from '@/lib/format'

import { useAircraftQuery } from './airlineApi'
import { useDeleteFlightMutation, useFlightsQuery, useSetFlightActiveMutation } from './flightsApi'
import { Failed, Loading, Title } from './parts'

/** A flight is a number on a route, flown by one aircraft. Its departures come from schedules. */
export function FlightsPage() {
  const { data: flights, error, isLoading, refetch } = useFlightsQuery()
  const { data: fleet } = useAircraftQuery()
  const codes = Object.fromEntries((fleet ?? []).map((aircraft) => [aircraft.id, aircraft.code]))
  return (
    <>
      <Title
        action={
          <Button asChild>
            <Link to="/airline/flights/new">Add flight</Link>
          </Button>
        }
      >
        Flights
      </Title>
      <div className="mt-8" aria-busy={isLoading}>
        {error && <Failed error={error} onRetry={refetch} />}
        {isLoading && <Loading />}
        {flights?.length === 0 && (
          <PageMessage title="No flights yet" className="py-4">
            Add a flight, then give it a schedule: travelers find it as soon as it has departures.
          </PageMessage>
        )}
        {flights?.length > 0 && (
          <ul className="border-line border-t">
            {flights.map((flight) => (
              <Row key={flight.id} flight={flight} aircraft={codes[flight.aircraftId]} />
            ))}
          </ul>
        )}
      </div>
    </>
  )
}

function Row({ flight, aircraft }) {
  const [setActive, activity] = useSetFlightActiveMutation()
  const [remove, removal] = useDeleteFlightMutation()
  const number = flightNumber(flight.flightNumber)
  return (
    <li className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-4 lg:grid-cols-[6rem_minmax(0,1fr)_7rem_6rem_auto]">
      <span className="font-data font-bold">{number}</span>
      <span className="max-lg:order-2 max-lg:col-span-2">
        {flight.departureAirport.city.name} ({flight.departureAirport.iataCode}) to {flight.arrivalAirport.city.name} (
        {flight.arrivalAirport.iataCode})
      </span>
      <span className="text-muted font-data text-[0.9375rem] max-lg:order-3 max-lg:col-span-2">{aircraft}</span>
      <span className="max-lg:order-1 max-lg:text-right">
        <Badge tone={flight.active ? 'good' : 'quiet'}>{flight.active ? 'Active' : 'Inactive'}</Badge>
      </span>
      <span className="flex flex-wrap gap-1 max-lg:order-4 max-lg:col-span-2 max-lg:mt-1 lg:gap-2">
        <Button asChild variant="secondary" className="h-10 px-4">
          <Link to={`/airline/schedules/new?flight=${flight.id}`} aria-label={`Schedule ${number}`}>
            Schedule
          </Link>
        </Button>
        <Button asChild variant="quiet" className="h-10 px-2.5 lg:px-4">
          <Link to={`/airline/flights/${flight.id}`} aria-label={`Edit ${number}`}>
            Edit
          </Link>
        </Button>
        <Button
          variant="quiet"
          className="h-10 px-2.5 lg:px-4"
          busy={activity.isLoading}
          aria-label={`${flight.active ? 'Deactivate' : 'Activate'} ${number}`}
          onClick={() => setActive({ id: flight.id, active: !flight.active })}
        >
          {flight.active ? 'Deactivate' : 'Activate'}
        </Button>
        <Confirm
          title={`Delete ${number}?`}
          text="Only a flight without schedules and departures can be deleted. Deactivate the others."
          confirmLabel="Delete"
          cancelLabel="Keep it"
          busy={removal.isLoading}
          error={removal.error}
          onConfirm={() => remove(flight.id)}
        >
          <Button variant="quiet" className="h-10 px-2.5 lg:px-4" aria-label={`Delete ${number}`}>
            Delete
          </Button>
        </Confirm>
      </span>
      {activity.error && (
        <Notice tone="error" className="order-5 col-span-full mt-2">
          {errorMessage(activity.error)}
        </Notice>
      )}
    </li>
  )
}
