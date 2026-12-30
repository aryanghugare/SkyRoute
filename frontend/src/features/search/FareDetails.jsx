import { ChevronDown } from 'lucide-react'

import { bagsText, changesText, refundText } from '@/lib/fareText'
import { money } from '@/lib/format'

const BENEFITS = {
  complimentaryMeals: 'Meals included',
  premiumMealChoice: 'Choice of premium meals',
  complimentaryBeverages: 'Drinks included',
  extraSeatSpace: 'Extra seat space',
  preferredSeatChoice: 'Choice of preferred seats',
  advanceSeatSelection: 'Seat selection in advance',
  guaranteedSeatTogether: 'Seats together guaranteed',
  priorityBoarding: 'Priority boarding',
  priorityCheckin: 'Priority check-in',
  fastTrackSecurity: 'Fast track at security',
  inFlightInternet: 'Internet on board',
  inFlightEntertainment: 'Entertainment on board',
  loungeAccess: 'Lounge access',
  airportTransfer: 'Airport transfer',
}

/** What the lowest fare includes, folded away until asked for. */
export function FareDetails({ flight }) {
  const { lowestFare: fare, aircraft, terminal } = flight
  const { baggagePolicy: baggage, benefits = {} } = fare
  const price = (amount) => <span className="font-data">{money(amount, fare.currency)}</span>
  const included = Object.keys(BENEFITS).filter((name) => benefits?.[name])
  const groups = [
    [
      'Price per traveler',
      [
        ['Base fare', price(fare.baseFare)],
        ['Taxes', price(fare.taxesAndFees)],
        ['Airline fees', price(fare.airlineFees)],
        ['Total', price(fare.totalPrice)],
      ],
    ],
    [
      'Bags',
      baggage
        ? [
            ['Cabin', bagsText(baggage.cabinPieces, baggage.cabinWeightPerPiece)],
            ['Checked', bagsText(baggage.checkInPieces, baggage.checkInWeightPerPiece)],
          ]
        : [['Allowance', 'Ask the airline']],
    ],
    [
      'Changes and refunds',
      fare.rules
        ? [
            ['Date change', changesText(fare)],
            ['Refund', refundText(fare)],
          ]
        : [['Rules', 'Ask the airline']],
    ],
    [
      'On board',
      [
        ['Aircraft', aircraft?.model],
        ['Terminal', terminal],
        ['Included', included.map((name) => BENEFITS[name]).join(', ')],
      ],
    ],
  ]
  return (
    <details className="group border-line border-t sm:col-span-2">
      <summary className="text-sky flex cursor-pointer list-none items-center gap-1.5 pt-4 font-bold [&::-webkit-details-marker]:hidden">
        Fare details
        <ChevronDown className="size-5 transition-transform group-open:rotate-180" aria-hidden />
      </summary>
      <p className="text-muted mt-3">{fare.name} fare, the lowest price in this cabin.</p>
      <div className="mt-4 grid gap-x-10 gap-y-6 sm:grid-cols-2">
        {groups.map(([title, rows]) => (
          <section key={title}>
            <h4 className="font-bold">{title}</h4>
            <dl className="mt-1.5 flex flex-col gap-1">
              {rows
                .filter(([, value]) => value)
                .map(([label, value]) => (
                  <div key={label} className="flex justify-between gap-6">
                    <dt className="text-muted whitespace-nowrap">{label}</dt>
                    <dd className="text-right">{value}</dd>
                  </div>
                ))}
            </dl>
          </section>
        ))}
      </div>
    </details>
  )
}
