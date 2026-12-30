import { Link } from 'react-router'

import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { errorMessage } from '@/lib/errors'
import { calendarDate, money } from '@/lib/format'

import { travelerName } from './draft'
import { FareFacts } from './FareFacts'

/** Everything once more before it costs money. */
export function ReviewStep({ draft, fare, seats, meals, price, busy, error, onEdit, onSeats, onPay }) {
  return (
    <div className="flex flex-col gap-10">
      <section>
        <Title onEdit={() => onEdit('travelers')} what="travelers">
          {draft.travelers.length > 1 ? 'Travelers' : 'Traveler'}
        </Title>
        <ul className="border-line mt-3 border-t">
          {draft.travelers.map((traveler, index) => {
            const seat = seats.find(({ id }) => id === draft.seatIds[index])
            const meal = meals.find(({ id }) => id === draft.mealIds[index])
            return (
              <li key={index} className="border-line flex justify-between gap-6 border-b py-3">
                <div className="min-w-0">
                  <p className="font-bold break-words">{travelerName(traveler, index)}</p>
                  <p className="text-muted text-[0.9375rem] leading-snug">
                    Born {calendarDate(traveler.dateOfBirth)}
                    {meal && `, ${meal.name}`}
                    {traveler.wheelchair && ', wheelchair at the airport'}
                  </p>
                </div>
                <p className="font-data shrink-0 text-lg font-bold">{seat?.seatNumber}</p>
              </li>
            )
          })}
        </ul>
      </section>
      <section>
        <Title onEdit={() => onEdit('travelers')} what="contact">
          Contact
        </Title>
        <p className="mt-2 break-words">
          {draft.contact.name}, {draft.contact.email}, {draft.contact.phone}
        </p>
      </section>
      <section>
        <h2 className="text-xl">{fare.name} fare</h2>
        <FareFacts fare={fare} />
      </section>
      <div>
        {error && (
          <Notice tone="error" className="mb-5">
            <p>{errorMessage(error)}</p>
            {error.status === 409 && (
              <p>
                Started this booking before? Then you can still pay for it under{' '}
                <Link to="/bookings" className="font-bold underline underline-offset-4">
                  My bookings
                </Link>
                .
              </p>
            )}
            {error.status === 409 && (
              <Button variant="secondary" className="mt-3" onClick={onSeats}>
                Look at the seats again
              </Button>
            )}
          </Notice>
        )}
        <Button size="lg" className="max-sm:w-full" busy={busy} onClick={onPay}>
          Pay {money(price.total, price.currency)}
        </Button>
        <p className="text-muted mt-3 max-w-prose">
          {draft.travelers.length > 1 ? 'Your seats are' : 'Your seat is'} kept for 15 minutes while you pay. Razorpay handles
          the payment; SkyRoute never sees your card.
        </p>
      </div>
    </div>
  )
}

function Title({ children, what, onEdit }) {
  return (
    <div className="flex items-center justify-between gap-4">
      <h2 className="text-xl">{children}</h2>
      <Button variant="quiet" className="-mr-3 px-3" aria-label={`Change ${what}`} onClick={onEdit}>
        Change
      </Button>
    </div>
  )
}
