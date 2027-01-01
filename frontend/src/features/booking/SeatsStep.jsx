import { useState } from 'react'

import { Button } from '@/components/ui/Button'
import { cn } from '@/lib/cn'
import { money, plural } from '@/lib/format'

import { travelerName } from './draft'
import { neighbour, toRows } from './seatMap'

const TYPES = { WINDOW: 'window', MIDDLE: 'middle', AISLE: 'aisle' }

function describe(seat, currency) {
  return [
    `Seat ${seat.seatNumber}`,
    TYPES[seat.type],
    seat.extraLegroom && 'extra legroom',
    seat.surcharge > 0 ? money(seat.surcharge, currency) : 'no extra cost',
  ]
    .filter(Boolean)
    .join(', ')
}

/** Choose a traveler, then a seat. After each choice the next traveler without a seat is up. */
export function SeatsStep({ draft, seats, currency, onChange, onDone }) {
  const { travelers, seatIds } = draft
  const [active, setActive] = useState(Math.max(0, seatIds.indexOf(null)))
  const { layout, rows } = toRows(seats)
  const [focused, setFocused] = useState(null)
  // One seat is in the tab order; the arrow keys go to the others.
  const entry = focused ?? seatIds.find(Boolean) ?? seats.find(({ status }) => status === 'AVAILABLE')?.id
  const surcharges = seats.map(({ surcharge }) => surcharge)
  const [lowest, highest] = [Math.min(...surcharges), Math.max(...surcharges)]
  const missing = seatIds.filter((id) => id === null).length

  function choose(seat) {
    const owner = seatIds.indexOf(seat.id)
    if (seat.status !== 'AVAILABLE' || (owner !== -1 && owner !== active)) {
      if (owner !== -1) {
        setActive(owner)
      }
      return
    }
    const next = seatIds.map((id, index) => (index === active ? (owner === active ? null : seat.id) : id))
    onChange({ seatIds: next })
    if (owner !== active && next.includes(null)) {
      setActive(next.indexOf(null))
    }
  }

  function move(event, seat) {
    if (event.key.startsWith('Arrow')) {
      event.preventDefault()
      const next = neighbour(rows, seat.id, event.key)
      if (next) {
        setFocused(next.id)
        document.getElementById(`seat-${next.id}`)?.focus()
      }
    }
  }

  return (
    <>
      <div role="group" aria-label="Who are you choosing a seat for?" className="flex flex-wrap gap-2">
        {travelers.map((traveler, index) => {
          const seat = seats.find(({ id }) => id === seatIds[index])
          return (
            <button
              key={index}
              type="button"
              aria-pressed={index === active}
              onClick={() => setActive(index)}
              className={cn(
                'border-control flex min-h-11 items-center gap-2 rounded-md border-2 px-3 py-1.5 text-left',
                index === active && 'border-sky bg-sky-soft',
              )}
            >
              {travelers.length > 1 && <span className="font-data text-sky font-bold">{index + 1}</span>}
              <span className="font-bold break-words">{travelerName(traveler, index)}</span>
              {seat ? (
                <span className="font-data">
                  {seat.seatNumber}
                  {seat.surcharge > 0 && <span className="text-muted"> {money(seat.surcharge, currency)}</span>}
                </span>
              ) : (
                <span className="text-muted">No seat</span>
              )}
            </button>
          )
        })}
      </div>

      {highest > 0 && (
        <p className="text-muted mt-4">
          {lowest > 0 ? 'Every seat costs extra' : 'Some seats cost extra'}, up to {money(highest, currency)}. You see the
          price when you choose one.
        </p>
      )}

      <ul className="text-muted mt-5 flex flex-wrap gap-x-5 gap-y-2 text-[0.9375rem]">
        <Key look="border-sky bg-page">Free</Key>
        <Key look="border-sky bg-sky-soft">Extra legroom</Key>
        <Key look="border-sky bg-sky">Yours</Key>
        <Key look="border-line bg-line">Taken</Key>
      </ul>

      <div className="border-line bg-panel mx-auto mt-5 max-w-md rounded-t-[8rem] rounded-b-2xl border-2 px-2 pt-20 pb-6 sm:px-8">
        <div
          role="group"
          aria-label="Seat map. Use the arrow keys to move between seats."
          className="mx-auto grid gap-1 sm:gap-1.5"
          style={{
            gridTemplateColumns: `1.75rem ${layout.map((column) => (column === 'aisle' ? 'minmax(0.5rem,1.5rem)' : 'minmax(0,2.75rem)')).join(' ')}`,
            justifyContent: 'center',
          }}
        >
          <span />
          {layout.map((column, index) => (
            <span key={index} aria-hidden className="font-data text-muted text-center text-sm">
              {column === 'aisle' ? '' : column}
            </span>
          ))}
          {rows.map((row) => (
            <Row key={row.number} row={row}>
              {(seat) => {
                const owner = seatIds.indexOf(seat.id)
                const free = seat.status === 'AVAILABLE'
                return (
                  <button
                    key={seat.id}
                    id={`seat-${seat.id}`}
                    type="button"
                    tabIndex={seat.id === entry ? 0 : -1}
                    aria-disabled={!free}
                    aria-pressed={owner !== -1}
                    aria-label={`${describe(seat, currency)}${free ? '' : ', taken'}${owner === -1 ? '' : `, chosen for ${travelerName(travelers[owner], owner)}`}`}
                    title={free ? describe(seat, currency) : `Seat ${seat.seatNumber} is taken`}
                    onFocus={() => setFocused(seat.id)}
                    onKeyDown={(event) => move(event, seat)}
                    onClick={() => choose(seat)}
                    className={cn(
                      'font-data flex aspect-square w-full items-center justify-center rounded-t-lg rounded-b-sm border-2 text-sm font-bold',
                      free ? 'border-sky bg-page hover:bg-sky-soft' : 'border-line bg-line cursor-not-allowed!',
                      free && seat.extraLegroom && 'bg-sky-soft',
                      owner !== -1 && 'bg-sky hover:bg-sky-deep text-on-sky',
                    )}
                  >
                    {owner !== -1 && owner + 1}
                  </button>
                )
              }}
            </Row>
          ))}
        </div>
      </div>

      <div className="mt-8">
        {missing > 0 && (
          <p className="text-muted mb-3">Choose {plural(missing, 'more seat')} to continue.</p>
        )}
        <Button size="lg" className="max-sm:w-full" disabled={missing > 0} onClick={onDone}>
          Continue to meals and extras
        </Button>
      </div>
    </>
  )
}

function Row({ row, children }) {
  return (
    <>
      <span className="font-data text-muted flex items-center justify-center text-sm" aria-hidden>
        {row.number}
      </span>
      {row.cells.map((cell, index) => (cell?.id ? children(cell) : <span key={index} />))}
    </>
  )
}

function Key({ look, children }) {
  return (
    <li className="flex items-center gap-2">
      <span className={cn('size-5 rounded-t-md rounded-b-xs border-2', look)} aria-hidden />
      {children}
    </li>
  )
}
