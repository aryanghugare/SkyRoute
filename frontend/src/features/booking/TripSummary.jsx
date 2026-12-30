import { clock, day, daysLater, duration, flightNumber, money, plural } from '@/lib/format'

/** The flight in a few lines. flight is a departure, or the copy of it inside a booking. */
export function TripLine({ from, to, number, airline, departure, arrival, minutes }) {
  const later = daysLater(departure, arrival)
  return (
    <div>
      <p className="text-lg leading-snug font-extrabold">
        {from} to {to}
      </p>
      <p className="mt-1 leading-snug">{day(departure)}</p>
      <p className="font-data mt-2 text-lg font-bold">
        {clock(departure)} – {clock(arrival)}
        {later !== 0 && (
          <span className="text-muted ml-1.5 font-sans text-[0.9375rem] font-normal">
            {later > 0 ? '+' : '−'}
            {plural(Math.abs(later), 'day')}
          </span>
        )}
      </p>
      <p className="text-muted mt-1 text-[0.9375rem] leading-snug">
        {airline} <span className="font-data">{flightNumber(number)}</span>, {duration(minutes)}
      </p>
    </div>
  )
}

export function PriceLines({ price: { lines, total, currency } }) {
  return (
    <dl className="flex flex-col gap-2">
      {lines.map(({ label, count, amount }) => (
        <div key={label} className="flex justify-between gap-4">
          <dt className="text-muted">
            {label}
            {count > 1 && ` × ${count}`}
          </dt>
          <dd className="font-data">{money(amount, currency)}</dd>
        </div>
      ))}
      <div className="border-line flex items-baseline justify-between gap-4 border-t pt-3 font-bold">
        <dt>Total</dt>
        <dd className="font-data text-xl" aria-live="polite">
          {money(total, currency)}
        </dd>
      </div>
    </dl>
  )
}
