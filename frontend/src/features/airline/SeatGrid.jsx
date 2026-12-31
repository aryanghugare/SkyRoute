import { useState } from 'react'

import { Button } from '@/components/ui/Button'
import { controlStyle } from '@/components/ui/Field'
import { Notice } from '@/components/ui/Notice'
import { cn } from '@/lib/cn'
import { errorMessage } from '@/lib/errors'
import { money } from '@/lib/format'

import { useSaveSeatMutation } from './cabinsApi'

const KIND = { WINDOW: 'window', MIDDLE: 'middle', AISLE: 'aisle' }

const describe = (seat) =>
  [
    `Seat ${seat.seatNumber}`,
    KIND[seat.type],
    seat.extraLegroom && 'extra legroom',
    seat.blocked && 'blocked',
    Number(seat.surcharge) > 0 && `${money(seat.surcharge)} extra`,
  ]
    .filter(Boolean)
    .join(', ')

/** All seats of a cabin as they sit in the aircraft. Choosing one opens it below the drawing. */
export function SeatGrid({ seatMap }) {
  const [chosenId, setChosenId] = useState(null)
  const chosen = seatMap.seats.find((seat) => seat.id === chosenId)
  const blocks = seatMap.layout.split('-').map(Number)
  // The first seat of every block but the first has the aisle on its left.
  const afterAisle = new Set(blocks.slice(0, -1).map((_, index) => blocks.slice(0, index + 1).reduce((a, b) => a + b, 0)))
  const rows = new Map()
  seatMap.seats.forEach((seat) => rows.set(seat.rowNumber, [...(rows.get(seat.rowNumber) ?? []), seat]))
  const letters = [...new Set(seatMap.seats.map((seat) => seat.columnLetter))].sort()
  const columns = letters.flatMap((letter, index) => (afterAisle.has(index) ? ['1.25rem', '2rem'] : ['2rem'])).join(' ')
  const rowStyle = { gridTemplateColumns: `2rem ${columns}` }
  return (
    <>
      <p className="text-muted mt-3 flex flex-wrap gap-x-5 gap-y-1 text-[0.9375rem]" aria-hidden>
        <Key className="border-control bg-page">Seat</Key>
        <Key className="border-sky bg-sky-soft">Extra legroom</Key>
        <Key className="border-line bg-panel">Blocked</Key>
      </p>
      <div className="mt-4 max-h-[44rem] overflow-auto pb-1">
        <div className="grid w-max gap-1" style={rowStyle} aria-hidden>
          <span />
          {letters.flatMap((letter, index) => [
            afterAisle.has(index) && <span key={`aisle-${letter}`} />,
            <span key={letter} className="font-data text-muted text-center text-sm">
              {letter}
            </span>,
          ])}
        </div>
        <ul className="mt-1 flex w-max flex-col gap-1">
          {[...rows].map(([row, seats]) => (
            <li key={row} className="grid items-center gap-1" style={rowStyle}>
              <span className="font-data text-muted text-sm" aria-hidden>
                {row}
              </span>
              {seats.flatMap((seat, index) => [
                afterAisle.has(index) && <span key={`aisle-${seat.id}`} aria-hidden />,
                <button
                  key={seat.id}
                  type="button"
                  aria-label={describe(seat)}
                  aria-pressed={seat.id === chosenId}
                  onClick={() => setChosenId(seat.id === chosenId ? null : seat.id)}
                  className={cn(
                    'font-data flex size-8 items-center justify-center rounded-t-md rounded-b-sm border-2 text-sm',
                    seat.blocked
                      ? 'border-line bg-panel text-muted line-through'
                      : seat.extraLegroom
                        ? 'border-sky bg-sky-soft'
                        : 'border-control bg-page',
                    seat.id === chosenId && 'outline-sky outline-3 outline-offset-1',
                  )}
                >
                  {seat.columnLetter}
                </button>,
              ])}
            </li>
          ))}
        </ul>
      </div>
      {chosen ? (
        <SeatEditor key={chosen.id} seat={chosen} />
      ) : (
        <p className="text-muted mt-4 text-[0.9375rem]">Choose a seat to block it or change its price.</p>
      )}
    </>
  )
}

function SeatEditor({ seat }) {
  const [save, { error, isLoading, isSuccess }] = useSaveSeatMutation()
  const [extraLegroom, setExtraLegroom] = useState(seat.extraLegroom)
  const [blocked, setBlocked] = useState(seat.blocked)
  const [surcharge, setSurcharge] = useState(String(Number(seat.surcharge)))
  const valid = /^\d{1,8}(\.\d{1,2})?$/.test(surcharge.trim())

  function submit(event) {
    event.preventDefault()
    if (valid) {
      save({ id: seat.id, extraLegroom, blocked, surcharge: Number(surcharge) })
    }
  }

  return (
    <form onSubmit={submit} noValidate className="border-line mt-4 rounded-lg border p-4">
      <h3 className="text-lg">
        Seat <span className="font-data">{seat.seatNumber}</span>, {KIND[seat.type]}
      </h3>
      <div className="mt-3 flex flex-wrap items-end gap-x-6 gap-y-3">
        <label className="flex min-h-11 cursor-pointer items-center gap-2">
          <input
            type="checkbox"
            checked={extraLegroom}
            onChange={({ target }) => setExtraLegroom(target.checked)}
            className="accent-sky size-5"
          />
          Extra legroom
        </label>
        <label className="flex min-h-11 cursor-pointer items-center gap-2">
          <input
            type="checkbox"
            checked={blocked}
            onChange={({ target }) => setBlocked(target.checked)}
            className="accent-sky size-5"
          />
          Blocked
        </label>
        <label className="flex w-32 flex-col gap-1.5 font-bold">
          Extra ₹
          <input
            inputMode="decimal"
            value={surcharge}
            aria-invalid={!valid || undefined}
            onChange={({ target }) => setSurcharge(target.value)}
            className={cn(controlStyle, 'font-normal')}
          />
        </label>
        <Button type="submit" variant="secondary" busy={isLoading} disabled={!valid}>
          Save seat
        </Button>
      </div>
      {!valid && <p className="text-danger mt-2 text-[0.9375rem]">Enter an amount of 0 or more.</p>}
      {error && (
        <Notice tone="error" className="mt-3">
          {errorMessage(error)}
        </Notice>
      )}
      {isSuccess && !error && (
        <p className="text-good mt-2 text-[0.9375rem]" role="status">
          Saved. Departures that are scheduled from now on get this seat.
        </p>
      )}
    </form>
  )
}

function Key({ className, children }) {
  return (
    <span className="flex items-center gap-1.5">
      <span className={cn('size-3.5 rounded-xs border-2', className)} />
      {children}
    </span>
  )
}
