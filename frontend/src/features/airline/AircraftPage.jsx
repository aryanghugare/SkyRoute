import { Link } from 'react-router'

import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Confirm } from '@/components/ui/Confirm'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { errorMessage } from '@/lib/errors'
import { calendarDate } from '@/lib/format'

import { useAircraftQuery, useRetireAircraftMutation } from './airlineApi'
import { AIRCRAFT_STATUS, seatsOf } from './labels'

/** The fleet: every aircraft of the airline, the retired ones last. */
export function AircraftPage() {
  const { data, error, isLoading, refetch } = useAircraftQuery()
  const fleet = [...(data ?? [])].sort((a, b) => (a.status === 'RETIRED') - (b.status === 'RETIRED'))
  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-3xl sm:text-4xl">Aircraft</h1>
        <Button asChild>
          <Link to="/airline/aircraft/new">Add aircraft</Link>
        </Button>
      </div>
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
        {data?.length === 0 && (
          <PageMessage title="No aircraft yet" className="py-4">
            A flight needs an aircraft: its cabins decide which seats you can sell.
          </PageMessage>
        )}
        {fleet.length > 0 && (
          <ul className="border-line border-t">
            {fleet.map((aircraft) => (
              <Row key={aircraft.id} aircraft={aircraft} />
            ))}
          </ul>
        )}
      </div>
    </>
  )
}

function Row({ aircraft }) {
  const [retire, { error, isLoading }] = useRetireAircraftMutation()
  const { label, tone } = AIRCRAFT_STATUS[aircraft.status]
  return (
    <li className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-4 md:grid-cols-[7rem_minmax(0,1fr)_minmax(0,1.4fr)_8.5rem_auto]">
      <span className="font-data font-bold">{aircraft.code}</span>
      <span className="max-md:order-2 max-md:col-span-2">
        {aircraft.manufacturer} {aircraft.model}
      </span>
      <span className="text-muted text-[0.9375rem] max-md:order-3 max-md:col-span-2">
        {seatsOf(aircraft)}
        {aircraft.nextMaintenanceDate && `. Maintenance on ${calendarDate(aircraft.nextMaintenanceDate)}`}
      </span>
      <span className="max-md:order-1 max-md:text-right">
        <Badge tone={tone}>{label}</Badge>
      </span>
      <span className="flex gap-2 max-md:order-4 max-md:col-span-2 max-md:mt-1">
        <Button asChild variant="secondary" className="h-10 px-4">
          <Link to={`/airline/aircraft/${aircraft.id}`} aria-label={`Edit ${aircraft.code}`}>
            Edit
          </Link>
        </Button>
        {aircraft.status !== 'RETIRED' && (
          <Confirm
            title={`Retire ${aircraft.code}?`}
            text="It can no longer be put on new flights. Flights that already use it keep it."
            confirmLabel="Retire"
            cancelLabel="Keep it"
            busy={isLoading}
            error={error}
            onConfirm={() => retire(aircraft.id)}
          >
            <Button variant="quiet" className="h-10 px-4" aria-label={`Retire ${aircraft.code}`}>
              Retire
            </Button>
          </Confirm>
        )}
      </span>
    </li>
  )
}
