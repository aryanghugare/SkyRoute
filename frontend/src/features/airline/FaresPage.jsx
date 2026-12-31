import { Link, useSearchParams } from 'react-router'

import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Confirm } from '@/components/ui/Confirm'
import { PageMessage } from '@/components/ui/PageMessage'
import { Select } from '@/components/ui/SelectField'
import { flightNumber, money } from '@/lib/format'

import { useDeleteFareMutation, useFaresQuery } from './faresApi'
import { useFlightsQuery } from './flightsApi'
import { CABIN_TYPE, FARE_TYPE } from './labels'
import { Failed, Loading, Title } from './parts'

/** What travelers pay: every flight needs at least one fare in each cabin it sells. */
export function FaresPage() {
  const [params, setParams] = useSearchParams()
  const flightId = params.get('flight') ?? ''
  const { data: fares, error, isLoading, refetch } = useFaresQuery()
  const { data: flights } = useFlightsQuery()
  const numbers = Object.fromEntries((flights ?? []).map((flight) => [flight.id, flight.flightNumber]))
  const shown = (fares ?? []).filter((fare) => !flightId || String(fare.flightId) === flightId)
  const adding = `/airline/fares/new${flightId ? `?flight=${flightId}` : ''}`
  return (
    <>
      <Title
        action={
          <Button asChild>
            <Link to={adding}>Add fare</Link>
          </Button>
        }
      >
        Fares
      </Title>
      <label className="mt-6 flex max-w-xs flex-col gap-1.5 font-bold">
        Flight
        <Select
          value={flightId}
          className="font-normal"
          onChange={({ target }) => setParams(target.value ? { flight: target.value } : {})}
        >
          <option value="">All flights</option>
          {(flights ?? []).map((flight) => (
            <option key={flight.id} value={flight.id}>
              {flightNumber(flight.flightNumber)}, {flight.departureAirport.iataCode} to {flight.arrivalAirport.iataCode}
            </option>
          ))}
        </Select>
      </label>
      <div className="mt-8" aria-busy={isLoading}>
        {error && <Failed error={error} onRetry={refetch} />}
        {isLoading && <Loading />}
        {fares && shown.length === 0 && (
          <PageMessage title={flightId ? 'This flight has no fares yet' : 'No fares yet'} className="py-4">
            Without a fare a flight does not show up in the search.
          </PageMessage>
        )}
        {shown.length > 0 && (
          <ul className="border-line border-t">
            {shown.map((fare) => (
              <Row key={fare.id} fare={fare} number={numbers[fare.flightId]} />
            ))}
          </ul>
        )}
      </div>
    </>
  )
}

function Row({ fare, number }) {
  const [remove, { error, isLoading }] = useDeleteFareMutation()
  const missing = [!fare.rules && 'rules', !fare.baggagePolicy && 'baggage'].filter(Boolean)
  return (
    <li className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-4 lg:grid-cols-[6rem_minmax(0,1fr)_8rem_9rem_auto]">
      <span className="font-data font-bold">{number ? flightNumber(number) : `Flight ${fare.flightId}`}</span>
      <span className="max-lg:order-2 max-lg:col-span-2">
        <span className="font-bold">{fare.name}</span>
        <span className="text-muted text-[0.9375rem]">
          {' '}
          {CABIN_TYPE[fare.cabinClass].label}, {FARE_TYPE[fare.type].toLowerCase()}
        </span>
      </span>
      <span className="font-data font-bold max-lg:order-1 lg:text-right">{money(fare.totalPrice, fare.currency)}</span>
      <span className="max-lg:order-3 max-lg:col-span-2">
        <Badge tone={missing.length ? 'todo' : 'good'}>{missing.length ? `No ${missing.join(', no ')}` : 'Complete'}</Badge>
      </span>
      <span className="flex gap-2 max-lg:order-4 max-lg:col-span-2 max-lg:mt-1">
        <Button asChild variant="secondary" className="h-10 px-4">
          <Link to={`/airline/fares/${fare.id}`} aria-label={`Edit ${fare.name} of ${number ?? fare.flightId}`}>
            Edit
          </Link>
        </Button>
        <Confirm
          title={`Delete ${fare.name}?`}
          text="Travelers can no longer book it. Bookings that were made with it keep their price."
          confirmLabel="Delete"
          cancelLabel="Keep it"
          busy={isLoading}
          error={error}
          onConfirm={() => remove(fare.id)}
        >
          <Button variant="quiet" className="h-10 px-4" aria-label={`Delete ${fare.name} of ${number ?? fare.flightId}`}>
            Delete
          </Button>
        </Confirm>
      </span>
    </li>
  )
}
