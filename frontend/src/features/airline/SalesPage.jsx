import { day, money, monthYear, plural } from '@/lib/format'

import { Failed, Loading, Title } from './parts'
import { useSalesQuery } from './serviceApi'

/** What the airline sold: confirmed bookings only, by the day they were made. */
export function SalesPage() {
  const { data, error, isLoading, refetch } = useSalesQuery()
  return (
    <>
      <Title>Sales</Title>
      <p className="text-muted mt-2 max-w-prose">Confirmed bookings, counted on the day they were made.</p>
      <div className="mt-6" aria-busy={isLoading}>
        {error && <Failed error={error} onRetry={refetch} />}
        {isLoading && <Loading />}
        {data && (
          <>
            <dl className="grid gap-4 sm:grid-cols-2">
              <Tile label="Today" sales={data.today} />
              <Tile label="This month" sales={data.thisMonth} />
            </dl>
            <Days days={data.last30Days} />
            <Months months={data.last12Months} />
          </>
        )}
      </div>
    </>
  )
}

function Tile({ label, sales }) {
  return (
    <div className="border-line rounded-lg border px-4 py-3">
      <dt className="text-muted text-[0.9375rem]">{label}</dt>
      <dd>
        <span className="font-data block text-2xl leading-tight font-bold">{money(sales.revenue)}</span>
        <span className="text-muted block text-[0.9375rem]">
          {plural(sales.bookings, 'booking')}, {plural(sales.passengers, 'traveler')}
        </span>
      </dd>
    </div>
  )
}

/** Thirty thin bars: the shape of the month matters here, the exact days are in the list for screen readers. */
function Days({ days }) {
  const highest = Math.max(...days.map(({ sales }) => Number(sales.revenue)))
  const best = days.find(({ sales }) => Number(sales.revenue) === highest)
  const total = days.reduce((sum, { sales }) => sum + Number(sales.revenue), 0)
  return (
    <section className="mt-10" aria-labelledby="days-title">
      <h2 id="days-title" className="text-xl">
        Last 30 days
      </h2>
      {highest === 0 ? (
        <p className="text-muted mt-2">No bookings in the last 30 days.</p>
      ) : (
        <>
          <p className="text-muted mt-1">
            {money(total)} in all. Best day: {day(best.date)} with {money(best.sales.revenue)}.
          </p>
          <ul className="border-line mt-4 flex h-40 items-end gap-0.5 border-b sm:gap-1">
            {days.map(({ date, sales }) => (
              <li key={date} className="flex h-full flex-1 items-end" title={`${day(date)}: ${money(sales.revenue)}`}>
                <span className="sr-only">
                  {day(date)}: {money(sales.revenue)} from {plural(sales.bookings, 'booking')}
                </span>
                <span
                  className={`w-full rounded-t-xs ${date === best.date ? 'bg-sky-deep' : 'bg-sky'}`}
                  style={{ height: `${Math.max(1, (Number(sales.revenue) / highest) * 100)}%` }}
                  aria-hidden
                />
              </li>
            ))}
          </ul>
          <p className="text-muted mt-1.5 flex justify-between text-[0.8125rem]" aria-hidden>
            <span>{day(days[0].date)}</span>
            <span>{day(days.at(-1).date)}</span>
          </p>
        </>
      )}
    </section>
  )
}

/** One row per month with a bar, so the numbers can be read on a phone as well. */
function Months({ months }) {
  const highest = Math.max(1, ...months.map(({ sales }) => Number(sales.revenue)))
  const newestFirst = [...months].reverse()
  return (
    <section className="mt-10" aria-labelledby="months-title">
      <h2 id="months-title" className="text-xl">
        Last 12 months
      </h2>
      <table className="mt-3 w-full">
        <thead className="text-muted text-left text-[0.9375rem]">
          <tr className="border-line border-b">
            <th scope="col" className="py-2 pr-4 font-normal">
              Month
            </th>
            <th scope="col" className="w-full py-2 pr-4 font-normal max-sm:hidden">
              <span className="sr-only">Share of the best month</span>
            </th>
            <th scope="col" className="py-2 pr-4 text-right font-normal">
              Bookings
            </th>
            <th scope="col" className="py-2 text-right font-normal">
              Revenue
            </th>
          </tr>
        </thead>
        <tbody>
          {newestFirst.map(({ month, sales }) => (
            <tr key={month} className="border-line border-b">
              <th scope="row" className="py-2.5 pr-4 text-left font-bold whitespace-nowrap">
                {monthYear(month)}
              </th>
              <td className="py-2.5 pr-4 max-sm:hidden" aria-hidden>
                <span
                  className="bg-sky block h-3 rounded-xs"
                  style={{ width: `${(Number(sales.revenue) / highest) * 100}%` }}
                />
              </td>
              <td className="font-data py-2.5 pr-4 text-right">{sales.bookings}</td>
              <td className="font-data py-2.5 text-right font-bold whitespace-nowrap">{money(sales.revenue)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  )
}
