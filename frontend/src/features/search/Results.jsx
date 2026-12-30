import { ChevronLeft, ChevronRight, SlidersHorizontal, X } from 'lucide-react'
import { Dialog } from 'radix-ui'
import { useSearchParams } from 'react-router'

import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { Select } from '@/components/ui/SelectField'
import { cn } from '@/lib/cn'
import { errorMessage } from '@/lib/errors'
import { addDays, calendarDay, day, plural } from '@/lib/format'

import { Filters } from './Filters'
import { countFilters, NO_FILTERS, readFilters, SORTS, toQuery, withFilters } from './resultFilters'
import { FlightCard } from './FlightCard'
import { useSearchFlightsQuery } from './searchApi'
import { CABINS } from './trip'

const byName = (a, b) => a.name.localeCompare(b.name)

/** What the filters can offer: only what flies on this route and day. */
function optionsOf(flights) {
  const airlines = new Map(flights.map(({ airline }) => [airline.id, airline]))
  const fares = flights.map(({ lowestFare }) => lowestFare).filter(Boolean)
  return {
    airlines: [...airlines.values()].sort(byName),
    alliances: [...new Set([...airlines.values()].map(({ alliance }) => alliance).filter(Boolean))].sort(),
    prices: fares.map(({ totalPrice }) => totalPrice),
    currency: fares[0]?.currency,
  }
}

export function Results({ trip, from, to }) {
  const [params, setParams] = useSearchParams()
  const filters = readFilters(params)
  const route = {
    departureAirportId: from.id,
    arrivalAirportId: to.id,
    date: trip.date,
    passengers: trip.travelers,
    cabinClass: trip.cabin,
  }
  const { data, error, isFetching, refetch } = useSearchFlightsQuery({ ...route, ...toQuery(filters) })
  const { data: all } = useSearchFlightsQuery({ ...route, size: 50 })

  const active = countFilters(filters)
  const change = (changes) => setParams(withFilters(params, changes), { replace: true, preventScrollReset: true })
  const goToPage = (page) => setParams(withFilters(params, { page: page > 1 ? page : null }))
  const goToDay = (date) => setParams(withFilters(params, { date }))
  const clear = () => change(NO_FILTERS)

  const flights = error ? [] : (data?.content ?? [])
  const total = data?.totalElements ?? 0
  const showFilters = active > 0 || all?.content.length > 1
  const panel = all && <Filters filters={filters} options={optionsOf(all.content)} onChange={change} />

  return (
    <section aria-busy={isFetching}>
      <div className="flex flex-wrap items-end justify-between gap-x-6 gap-y-4">
        <div>
          <h1 className="text-3xl">
            {from.city.name} to {to.city.name}
          </h1>
          <p className="text-muted mt-2" role="status">
            {day(trip.date)}, {plural(trip.travelers, 'traveler')}, {CABINS[trip.cabin]}
            {data && !isFetching && !error && `: ${plural(total, 'flight')}`}
          </p>
        </div>
        <div className="flex gap-2 max-sm:w-full">
          <Button
            variant="secondary"
            className="px-3 max-sm:flex-1"
            disabled={trip.date <= calendarDay()}
            onClick={() => goToDay(addDays(trip.date, -1))}
          >
            <ChevronLeft className="size-5" aria-hidden />
            Day before
          </Button>
          <Button variant="secondary" className="px-3 max-sm:flex-1" onClick={() => goToDay(addDays(trip.date, 1))}>
            Day after
            <ChevronRight className="size-5" aria-hidden />
          </Button>
        </div>
      </div>

      <div className={cn('mt-6', showFilters && 'lg:grid lg:grid-cols-[16rem_minmax(0,1fr)] lg:gap-10')}>
        {showFilters && (
          <aside aria-label="Filters" className="max-lg:hidden">
            <div className="mb-5 flex h-12 items-center justify-between">
              <h2 className="text-xl">Filters</h2>
              {active > 0 && (
                <Button variant="quiet" className="-mr-3 px-3" onClick={clear}>
                  Clear all
                </Button>
              )}
            </div>
            {panel}
          </aside>
        )}
        <div>
          {showFilters && (
            <div className="mb-5 flex items-center gap-3 lg:justify-end">
              <FilterSheet active={active} total={total} busy={isFetching} onClear={clear}>
                {panel}
              </FilterSheet>
              <label htmlFor="sort" className="text-muted max-lg:sr-only">
                Sort by
              </label>
              <div className="max-lg:flex-1 lg:w-60">
                <Select id="sort" value={filters.sort} onChange={(event) => change({ sort: event.target.value })}>
                  {Object.entries(SORTS).map(([value, { label }]) => (
                    <option key={value} value={value}>
                      {label}
                    </option>
                  ))}
                </Select>
              </div>
            </div>
          )}
          <div className={cn('flex flex-col gap-4 transition-opacity', isFetching && data && 'opacity-60')}>
            {error && !isFetching && (
              <Notice tone="error">
                <p>{errorMessage(error)}</p>
                <Button variant="secondary" className="mt-3" onClick={refetch}>
                  Try again
                </Button>
              </Notice>
            )}
            {isFetching && !flights.length && <CardSkeletons />}
            {flights.map((flight) => (
              <FlightCard key={flight.id} flight={flight} travelers={trip.travelers} cabin={trip.cabin} />
            ))}
            {!isFetching && !error && !flights.length && (
              <Nothing trip={trip} from={from} to={to} filtered={active > 0} total={total} onClear={clear} />
            )}
          </div>
          {!error && data?.totalPages > 1 && <Pages page={filters.page} last={data.totalPages} onChange={goToPage} />}
        </div>
      </div>
    </section>
  )
}

function Nothing({ trip, from, to, filtered, total, onClear }) {
  if (total > 0) {
    return <PageMessage title="This page is empty">The flights are on the pages before.</PageMessage>
  }
  if (filtered) {
    return (
      <PageMessage
        title="No flight matches your filters"
        action={
          <Button variant="secondary" onClick={onClear}>
            Clear all filters
          </Button>
        }
      >
        Remove a filter to see more flights.
      </PageMessage>
    )
  }
  return (
    <PageMessage title="No flights on this day">
      Nothing with {plural(trip.travelers, 'free seat')} in {CABINS[trip.cabin].toLowerCase()} from {from.city.name} to{' '}
      {to.city.name}. Try another day or cabin.
    </PageMessage>
  )
}

/** The same filters in a panel over the page, for screens without room for a sidebar. */
function FilterSheet({ active, total, busy, onClear, children }) {
  return (
    <Dialog.Root>
      <Dialog.Trigger asChild>
        <Button variant="secondary" className="h-12 px-4 lg:hidden">
          <SlidersHorizontal className="size-5" aria-hidden />
          Filters{active > 0 && ` (${active})`}
        </Button>
      </Dialog.Trigger>
      <Dialog.Portal>
        <Dialog.Overlay className="bg-ink/60 fixed inset-0 z-50 lg:hidden" />
        <Dialog.Content
          aria-describedby={undefined}
          className="bg-page fixed inset-y-0 right-0 z-50 flex w-full max-w-md flex-col shadow-xl lg:hidden"
        >
          <div className="border-line flex items-center justify-between border-b px-4 py-3">
            <Dialog.Title className="text-xl">Filters</Dialog.Title>
            <Dialog.Close asChild>
              <Button variant="quiet" className="w-11 px-0" aria-label="Close filters">
                <X className="size-6" aria-hidden />
              </Button>
            </Dialog.Close>
          </div>
          <div className="flex-1 overflow-y-auto px-4 py-5">{children}</div>
          <div className="border-line flex gap-3 border-t p-4">
            {active > 0 && (
              <Button variant="secondary" onClick={onClear}>
                Clear all
              </Button>
            )}
            <Dialog.Close asChild>
              <Button className="flex-1">{busy ? 'Show flights' : `Show ${plural(total, 'flight')}`}</Button>
            </Dialog.Close>
          </div>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  )
}

function Pages({ page, last, onChange }) {
  return (
    <nav aria-label="Pages" className="mt-8 flex items-center justify-center gap-4">
      <Button variant="secondary" disabled={page <= 1} onClick={() => onChange(Math.min(page - 1, last))}>
        Previous
      </Button>
      <span>
        Page {page} of {last}
      </span>
      <Button variant="secondary" disabled={page >= last} onClick={() => onChange(page + 1)}>
        Next
      </Button>
    </nav>
  )
}

function CardSkeletons() {
  return Array.from({ length: 4 }, (_, index) => (
    <div key={index} className="bg-panel h-64 animate-pulse rounded-lg sm:h-48" aria-hidden />
  ))
}
