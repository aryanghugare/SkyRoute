import { Link } from 'react-router'

import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { useAirportsQuery } from '@/features/search/searchApi'
import { cn } from '@/lib/cn'
import { errorMessage } from '@/lib/errors'
import { count, moment, plural } from '@/lib/format'

import { useAccountCountQuery, useAirlinesQuery, useCitiesQuery } from './adminApi'
import { AIRLINE_STATUS } from './labels'

const STATUSES = Object.keys(AIRLINE_STATUS)
const BAR = { PENDING: 'bg-sky', ACTIVE: 'bg-good', SUSPENDED: 'bg-danger', BANNED: 'bg-control' }

/** The platform at a glance: who waits for a decision, and how much there is of everything. */
export function Overview() {
  // One small request per status: the answer says how many there are, and for the waiting ones who.
  const byStatus = {
    PENDING: useAirlinesQuery({ status: 'PENDING', size: 5 }),
    ACTIVE: useAirlinesQuery({ status: 'ACTIVE', size: 1 }),
    SUSPENDED: useAirlinesQuery({ status: 'SUSPENDED', size: 1 }),
    BANNED: useAirlinesQuery({ status: 'BANNED', size: 1 }),
  }
  const accounts = useAccountCountQuery()
  const cities = useCitiesQuery({})
  const airports = useAirportsQuery()
  const queries = [...Object.values(byStatus), accounts, cities, airports]
  const error = queries.find((query) => query.error)?.error
  const totals = Object.fromEntries(STATUSES.map((status) => [status, byStatus[status].data?.totalElements]))
  const known = STATUSES.every((status) => totals[status] !== undefined)
  const all = known ? STATUSES.reduce((sum, status) => sum + totals[status], 0) : undefined
  const waiting = byStatus.PENDING.data

  return (
    <>
      <h1 className="text-3xl sm:text-4xl">Overview</h1>
      {error && (
        <Notice tone="error" className="mt-6">
          <p>{errorMessage(error)}</p>
          <Button variant="secondary" className="mt-3" onClick={() => queries.forEach((query) => query.refetch())}>
            Try again
          </Button>
        </Notice>
      )}
      <dl className="mt-6 grid grid-cols-2 gap-4 lg:grid-cols-4">
        <Tile label="Airlines" value={all} note={known && `${count(totals.ACTIVE)} approved`} to="/admin/airlines" />
        <Tile label="Accounts" value={accounts.data} note="travelers, airlines and admins" />
        <Tile label="Cities" value={cities.data?.totalElements} note="airports belong to them" to="/admin/cities" />
        <Tile label="Airports" value={airports.data?.length} note="flights leave and land here" to="/admin/airports" />
      </dl>

      <div className="mt-10 grid gap-x-12 gap-y-10 lg:grid-cols-2">
        <section aria-labelledby="waiting-title">
          <h2 id="waiting-title" className="text-xl">
            Waiting for a decision
          </h2>
          {waiting?.totalElements === 0 && <p className="text-muted mt-3">No airline is waiting. Nothing to do here.</p>}
          {waiting?.totalElements > 0 && (
            <>
              <ul className="border-line mt-3 border-t">
                {waiting.content.map((airline) => (
                  <li
                    key={airline.id}
                    className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-4 border-b py-2.5"
                  >
                    <span className="leading-snug">
                      <span className="font-data font-bold">{airline.iataCode}</span> {airline.name}
                      <span className="text-muted block text-[0.9375rem]">
                        {airline.country}, registered {moment(airline.createdAt)}
                      </span>
                    </span>
                  </li>
                ))}
              </ul>
              <Button asChild variant="secondary" className="mt-4">
                <Link to="/admin/airlines?status=PENDING">
                  Review {plural(waiting.totalElements, 'airline')}
                </Link>
              </Button>
            </>
          )}
        </section>

        <section aria-labelledby="status-title">
          <h2 id="status-title" className="text-xl">
            Airlines by status
          </h2>
          {known && all === 0 && <p className="text-muted mt-3">No airline has registered yet.</p>}
          {known && all > 0 && (
            <ul className="border-line mt-3 border-t">
              {STATUSES.map((status) => (
                <li key={status} className="border-line grid grid-cols-[6.5rem_minmax(0,1fr)_2.5rem] items-center gap-x-4 border-b py-2.5">
                  <Link to={`/admin/airlines?status=${status}`} className="text-sky font-bold hover:underline">
                    {AIRLINE_STATUS[status].label}
                  </Link>
                  <span aria-hidden>
                    <span
                      className={`block h-3 rounded-xs ${BAR[status]}`}
                      style={{ width: `${(totals[status] / all) * 100}%`, minWidth: totals[status] ? '0.25rem' : 0 }}
                    />
                  </span>
                  <span className="font-data text-right font-bold">{count(totals[status])}</span>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </>
  )
}

function Tile({ label, value, note, to }) {
  return (
    <div className={cn('border-line relative rounded-lg border px-4 py-3', to && 'hover:border-sky')}>
      <dt className="text-muted text-[0.9375rem]">
        {to ? (
          // The link covers the whole tile, so it is easy to hit with a thumb.
          <Link to={to} className="text-sky font-bold after:absolute after:inset-0 after:rounded-lg">
            {label}
          </Link>
        ) : (
          label
        )}
      </dt>
      <dd>
        <span className="font-data block text-2xl leading-tight font-bold">{value === undefined ? '–' : count(value)}</span>
        {note && <span className="text-muted block text-[0.9375rem]">{note}</span>}
      </dd>
    </div>
  )
}
