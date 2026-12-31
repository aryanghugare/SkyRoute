import { Link, useLocation } from 'react-router'

import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Confirm } from '@/components/ui/Confirm'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { calendarDate, day, flightNumber, plural } from '@/lib/format'

import { useSchedulesQuery, useStopScheduleMutation } from './flightsApi'
import { DAYS, RECURRENCE } from './labels'
import { Failed, Loading, Title } from './parts'

/** A schedule says when a flight leaves, over a range of dates. It creates the departures. */
export function SchedulesPage() {
  const { data: schedules, error, isLoading, refetch } = useSchedulesQuery()
  // The form sends its result along when it comes back here.
  const created = useLocation().state?.created
  return (
    <>
      <Title
        action={
          <Button asChild>
            <Link to="/airline/schedules/new">Add schedule</Link>
          </Button>
        }
      >
        Schedules
      </Title>
      {created && <Created result={created} />}
      <div className="mt-8" aria-busy={isLoading}>
        {error && <Failed error={error} onRetry={refetch} />}
        {isLoading && <Loading />}
        {schedules?.length === 0 && (
          <PageMessage title="No schedules yet" className="py-4">
            A schedule puts a flight on sale: one departure for every day it covers.
          </PageMessage>
        )}
        {schedules?.length > 0 && (
          <ul className="border-line border-t">
            {schedules.map((schedule) => (
              <Row key={schedule.id} schedule={schedule} />
            ))}
          </ul>
        )}
      </div>
    </>
  )
}

function Created({ result }) {
  const { schedule, departuresCreated, skipped } = result
  return (
    <Notice tone={skipped.length ? 'info' : 'success'} className="mt-6">
      <p className="font-bold">
        {flightNumber(schedule.flightNumber)} now has {plural(departuresCreated, 'new departure')}.
      </p>
      {skipped.length > 0 && (
        <>
          <p>{plural(skipped.length, 'date was', 'dates were')} left out:</p>
          <ul className="mt-1 list-disc pl-5">
            {skipped.slice(0, 5).map(({ departureTime, reason }) => (
              <li key={departureTime}>
                {day(departureTime)}: {reason}
              </li>
            ))}
            {skipped.length > 5 && <li>and {skipped.length - 5} more</li>}
          </ul>
        </>
      )}
    </Notice>
  )
}

const daysOf = (schedule) =>
  schedule.recurrenceType === 'CUSTOM'
    ? DAYS.filter(([value]) => schedule.operatingDays.includes(value))
        .map(([, short]) => short)
        .join(', ')
    : RECURRENCE[schedule.recurrenceType]

function Row({ schedule }) {
  const [stop, { data: stopped, error, isLoading }] = useStopScheduleMutation()
  const number = flightNumber(schedule.flightNumber)
  const once = schedule.recurrenceType === 'NONE'
  return (
    <li className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-4 lg:grid-cols-[6rem_9rem_minmax(0,1fr)_6rem_5rem]">
      <span className="font-data font-bold">{number}</span>
      <span className="font-data max-lg:order-2 max-lg:col-span-2">
        {schedule.departureTime.slice(0, 5)} to {schedule.arrivalTime.slice(0, 5)}
        {schedule.arrivalDayOffset !== 0 && (
          <span className="text-muted font-sans text-[0.9375rem]">
            {' '}
            {schedule.arrivalDayOffset > 0 ? '+' : '−'}
            {Math.abs(schedule.arrivalDayOffset)} d
          </span>
        )}
      </span>
      <span className="text-muted text-[0.9375rem] max-lg:order-3 max-lg:col-span-2">
        {daysOf(schedule)}, {calendarDate(schedule.startDate)}
        {!once && ` to ${calendarDate(schedule.endDate)}`}
      </span>
      <span className="max-lg:order-1 max-lg:text-right">
        <Badge tone={schedule.active ? 'good' : 'quiet'}>{schedule.active ? 'Running' : 'Stopped'}</Badge>
      </span>
      <span className="max-lg:order-4 max-lg:col-span-2 max-lg:mt-1">
        {schedule.active && (
          <Confirm
            title={`Stop this schedule of ${number}?`}
            text="Its departures that are still to come are cancelled. Departures with bookings stay: cancel them one by one."
            confirmLabel="Stop schedule"
            cancelLabel="Keep it"
            busy={isLoading}
            error={error}
            onConfirm={() => stop(schedule.id)}
          >
            <Button variant="quiet" className="h-10 px-4" aria-label={`Stop the schedule of ${number}`}>
              Stop
            </Button>
          </Confirm>
        )}
      </span>
      {stopped && (
        <Notice tone={stopped.keptWithBookings.length ? 'info' : 'success'} className="order-5 col-span-full mt-2">
          {plural(stopped.cancelled, 'departure was', 'departures were')} cancelled.
          {stopped.keptWithBookings.length > 0 &&
            ` ${plural(stopped.keptWithBookings.length, 'departure has', 'departures have')} bookings and still ${
              stopped.keptWithBookings.length === 1 ? 'flies' : 'fly'
            }, the first on ${day(stopped.keptWithBookings[0])}.`}
        </Notice>
      )}
    </li>
  )
}
