import { useSelector } from 'react-redux'
import { Link } from 'react-router'

import { selectUser } from '@/app/session'
import { Button } from '@/components/ui/Button'
import { WingView } from '@/components/WingView'
import { SearchForm } from '@/features/search/SearchForm'
import { readTrip } from '@/features/search/trip'
import { calendarDay } from '@/lib/format'
import { useTitle } from '@/lib/useTitle'

/** Nothing chosen yet, tomorrow, one traveler. */
const START = { ...readTrip(new URLSearchParams()), date: calendarDay(1) }

const STOPS = [
  {
    title: 'Compare every airline',
    text: 'One search shows the departures of all airlines with their final price, taxes and fees included.',
  },
  {
    title: 'Pick your exact seats',
    text: 'See the cabin row by row. Your seats are kept for 15 minutes while you pay.',
  },
  {
    title: 'Get tickets by email',
    text: 'Once the payment arrives, every traveler has a ticket number and you have it all in one email.',
  },
]

export function HomePage() {
  useTitle()
  const user = useSelector(selectUser)
  return (
    <>
      <section className="relative isolate overflow-hidden text-white">
        <WingView className="-z-10" wingClassName="md:-right-28" />
        <div className="wrap pt-12 pb-80 sm:pt-16">
          <h1 className="max-w-2xl text-[2.5rem] sm:text-6xl">Every airline’s seats in one place</h1>
          <p className="mt-5 max-w-md text-xl leading-snug">
            Search flights across airlines, choose where you sit and pay once.
          </p>
        </div>
      </section>
      <div className="wrap relative -mt-44 md:-mt-36">
        <SearchForm trip={START} />
      </div>

      <section className="wrap py-16 sm:py-20">
        <h2 className="text-3xl sm:text-4xl">From search to boarding</h2>
        <ol className="mt-10 grid gap-8 md:grid-cols-3 md:gap-0">
          {STOPS.map((stop, index) => (
            <li key={stop.title} className="relative pl-10 md:pt-10 md:pr-10 md:pl-0">
              {/* the route line between the stops */}
              {index < STOPS.length - 1 && (
                <span
                  className="bg-sky absolute top-3 left-[0.6875rem] h-[calc(100%+2rem)] w-0.5 md:top-[0.6875rem] md:left-0 md:h-0.5 md:w-full"
                  aria-hidden
                />
              )}
              <span
                className={`border-page absolute top-1 left-0 size-6 rounded-full border-4 md:top-0 ${
                  index === STOPS.length - 1 ? 'bg-signal' : 'bg-sky'
                }`}
                aria-hidden
              />
              <h3 className="text-xl">{stop.title}</h3>
              <p className="text-muted mt-2">{stop.text}</p>
            </li>
          ))}
        </ol>
      </section>

      {!user && (
        <section className="bg-sky-deep text-white">
          <div className="wrap flex flex-col gap-8 py-16 md:flex-row md:items-center md:justify-between">
            <div className="max-w-xl">
              <h2 className="text-3xl sm:text-4xl">Do you run an airline?</h2>
              <p className="mt-4 text-lg">
                Add your aircraft, draw the seat map, set fares and extras, and sell to every traveler on SkyRoute.
              </p>
            </div>
            <Button asChild size="lg" variant="secondary" className="self-start md:self-auto">
              <Link to="/signup?for=airline">Register your airline</Link>
            </Button>
          </div>
        </section>
      )}
    </>
  )
}
