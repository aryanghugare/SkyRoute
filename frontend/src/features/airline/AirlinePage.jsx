import { useEffect, useRef } from 'react'
import { Navigate, NavLink, Outlet, useLocation } from 'react-router'

import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { cn } from '@/lib/cn'
import { errorMessage } from '@/lib/errors'
import { useTitle } from '@/lib/useTitle'

import { useMyAirlineQuery } from './airlineApi'
import { AirlineStatus } from './AirlineStatus'
import { RegisterAirline } from './RegisterAirline'

/** The parts of the airline area. A part is added here once its page exists. */
const SECTIONS = [
  { to: '/airline', label: 'Overview', end: true },
  { to: '/airline/aircraft', label: 'Aircraft' },
  { to: '/airline/cabins', label: 'Cabins' },
  { to: '/airline/flights', label: 'Flights' },
  { to: '/airline/fares', label: 'Fares' },
  { to: '/airline/schedules', label: 'Schedules' },
  { to: '/airline/departures', label: 'Departures' },
  { to: '/airline/meals', label: 'Meals' },
  { to: '/airline/extras', label: 'Extras' },
  { to: '/airline/sales', label: 'Sales' },
  { to: '/airline/audit', label: 'Audit log' },
]

const tabStyle = ({ isActive }) =>
  cn(
    'hover:text-sky -mb-px flex h-11 items-center border-b-2 px-3 font-bold whitespace-nowrap',
    isActive ? 'border-sky text-sky' : 'text-muted border-transparent',
  )

/**
 * Where an airline account works. Until the airline is approved there is one page only: register,
 * then see how the application stands. After that its sections open up.
 */
export function AirlinePage() {
  // Approval happens elsewhere, so look again every half minute.
  const { data: airline, error, isLoading, refetch } = useMyAirlineQuery(undefined, { pollingInterval: 30_000 })
  const { pathname } = useLocation()
  const registered = airline && error?.status !== 404
  const approved = registered && airline.status === 'ACTIVE'
  useTitle(approved ? airline.name : 'My airline')
  const tabs = useRef(null)
  useEffect(() => {
    // The tabs do not all fit on a phone, so bring the open one into view.
    tabs.current?.querySelector('[aria-current="page"]')?.scrollIntoView?.({ block: 'nearest', inline: 'center' })
  }, [pathname, approved])
  if (isLoading) {
    return (
      <div className="wrap max-w-3xl py-8" aria-busy>
        <div className="bg-panel h-10 w-64 animate-pulse rounded-md" />
        <div className="bg-panel mt-6 h-72 animate-pulse rounded-lg" />
      </div>
    )
  }
  if (approved) {
    return (
      <div className="wrap py-6 sm:py-8">
        <p className="text-muted text-[0.9375rem] font-bold">
          {airline.name} <span className="font-data">{airline.iataCode}</span>
        </p>
        <nav ref={tabs} aria-label="Airline" className="border-line mt-1 flex gap-2 overflow-x-auto border-b">
          {SECTIONS.map(({ to, label, end }) => (
            <NavLink key={to} to={to} end={end} className={tabStyle}>
              {label}
            </NavLink>
          ))}
        </nav>
        <div className="pt-8 pb-6">
          <Outlet context={airline} />
        </div>
      </div>
    )
  }
  if (pathname !== '/airline') {
    return <Navigate to="/airline" replace />
  }
  return (
    <div className="wrap max-w-3xl py-6 sm:py-8">
      {error?.status === 404 && <RegisterAirline />}
      {error && error.status !== 404 && !airline && (
        <Notice tone="error">
          <p>{errorMessage(error)}</p>
          <Button variant="secondary" className="mt-3" onClick={refetch}>
            Try again
          </Button>
        </Notice>
      )}
      {registered && <AirlineStatus airline={airline} />}
    </div>
  )
}
