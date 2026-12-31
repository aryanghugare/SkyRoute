import { Link, useSearchParams } from 'react-router'

import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { controlStyle } from '@/components/ui/Field'
import { PageMessage } from '@/components/ui/PageMessage'
import { Pages } from '@/components/ui/Pages'
import { Select } from '@/components/ui/SelectField'
import { cn } from '@/lib/cn'
import { calendarDay, clock, count, day, daysLater, flightNumber } from '@/lib/format'

import { useDeparturesQuery, useFlightsQuery } from './flightsApi'
import { DEPARTURE_STATUS } from './labels'
import { Failed, Loading, Title } from './parts'

const isDate = (text) => /^\d{4}-\d{2}-\d{2}$/.test(text ?? '')

/** The departures of one day. The day and the flight are in the address, so a view can be shared. */
export function DeparturesPage() {
  const [params, setParams] = useSearchParams()
  const date = isDate(params.get('date')) ? params.get('date') : calendarDay()
  const flightId = params.get('flight') ?? ''
  const page = Math.max(1, Math.trunc(Number(params.get('page'))) || 1)
  const { data: flights } = useFlightsQuery()
  const { data, error, isFetching, refetch } = useDeparturesQuery(
    { date, flightId: flightId || undefined, page: page - 1 },
    { refetchOnMountOrArgChange: true },
  )
  const open = (changes) => {
    const next = { date, flight: flightId, page, ...changes }
    setParams(Object.fromEntries(Object.entries(next).filter(([, value]) => value && value !== 1)))
  }
  const departures = data?.content ?? []
  return (
    <>
      <Title>Departures</Title>
      <div className="mt-6 grid gap-4 sm:grid-cols-[14rem_16rem]">
        <label className="flex flex-col gap-1.5 font-bold">
          Day
          <input
            type="date"
            value={date}
            className={cn(controlStyle, 'font-normal')}
            onChange={({ target }) => isDate(target.value) && open({ date: target.value, page: 1 })}
          />
        </label>
        <label className="flex flex-col gap-1.5 font-bold">
          Flight
          <Select
            value={flightId}
            className="font-normal"
            onChange={({ target }) => open({ flight: target.value, page: 1 })}
          >
            <option value="">All flights</option>
            {(flights ?? []).map((flight) => (
              <option key={flight.id} value={flight.id}>
                {flightNumber(flight.flightNumber)}, {flight.departureAirport.iataCode} to {flight.arrivalAirport.iataCode}
              </option>
            ))}
          </Select>
        </label>
      </div>
      <div className="mt-8" aria-busy={isFetching}>
        {error && !isFetching && <Failed error={error} onRetry={refetch} />}
        {!data && isFetching && <Loading />}
        {!error && data && departures.length === 0 && !isFetching && (
          <PageMessage
            title={`Nothing leaves on ${day(date)}`}
            className="py-4"
            action={
              <Button asChild variant="secondary">
                <Link to="/airline/schedules/new">Add schedule</Link>
              </Button>
            }
          >
            Departures come from schedules.
          </PageMessage>
        )}
        {!error && departures.length > 0 && (
          <ul className={cn('border-line border-t transition-opacity', isFetching && 'opacity-60')}>
            {departures.map((departure) => (
              <Row key={departure.id} departure={departure} />
            ))}
          </ul>
        )}
        {!error && data?.totalPages > 1 && (
          <Pages page={page} last={data.totalPages} onChange={(next) => open({ page: next })} />
        )}
      </div>
    </>
  )
}

function Row({ departure }) {
  const { label, tone } = DEPARTURE_STATUS[departure.status]
  const later = daysLater(departure.departureTime, departure.arrivalTime)
  const sold = (departure.totalSeats ?? 0) - (departure.availableSeats ?? 0)
  const number = flightNumber(departure.flightNumber)
  return (
    <li className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-4 lg:grid-cols-[6rem_9rem_minmax(0,1fr)_9rem_7rem_auto]">
      <span className="font-data font-bold">{number}</span>
      <span className="font-data max-lg:order-2 max-lg:col-span-2">
        {clock(departure.departureTime)} to {clock(departure.arrivalTime)}
        {later > 0 && <span className="text-muted font-sans text-[0.9375rem]"> +{later} d</span>}
      </span>
      <span className="max-lg:order-3 max-lg:col-span-2">
        {departure.departureAirport.iataCode} to {departure.arrivalAirport.iataCode}
        <span className="text-muted text-[0.9375rem]">
          {departure.terminal && `, terminal ${departure.terminal}`}
          {departure.gate && `, gate ${departure.gate}`}
        </span>
      </span>
      <span className="text-muted text-[0.9375rem] max-lg:order-4 max-lg:col-span-2">
        {count(sold)} of {count(departure.totalSeats ?? 0)} seats sold
      </span>
      <span className="max-lg:order-1 max-lg:text-right">
        <Badge tone={tone}>{label}</Badge>
      </span>
      <span className="max-lg:order-5 max-lg:col-span-2 max-lg:mt-1">
        <Button asChild variant="secondary" className="h-10 px-4">
          <Link to={`/airline/departures/${departure.id}`} aria-label={`Change ${number} at ${clock(departure.departureTime)}`}>
            Change
          </Link>
        </Button>
      </span>
    </li>
  )
}
