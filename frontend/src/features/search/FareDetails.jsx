import { ChevronDown } from 'lucide-react'

import { money, plural } from '@/lib/format'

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

const bags = (pieces, weight) =>
  pieces ? `${plural(pieces, 'bag')}${weight ? `, ${pieces > 1 ? 'each ' : ''}up to ${weight} kg` : ''}` : 'Not included'

const until = (count, unit) => (count ? ` until ${plural(count, unit)} before departure` : '')

function changes({ rules, benefits, currency }) {
  if (!rules?.changeable) {
    return benefits?.freeDateChange ? 'Free' : 'Not possible'
  }
  const free = benefits?.freeDateChange || !rules.changeFee
  return `${free ? 'Free' : `For ${money(rules.changeFee, currency)}`}${until(rules.changeDeadlineHours, 'hour')}`
}

function refund({ rules, currency }) {
  if (!rules?.refundable) {
    return 'Not possible'
  }
  const fee = rules.cancellationFee ? `Minus a fee of ${money(rules.cancellationFee, currency)}` : 'In full'
  return `${fee}${until(rules.refundDeadlineDays, 'day')}`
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
            ['Cabin', bags(baggage.cabinPieces, baggage.cabinWeightPerPiece)],
            ['Checked', bags(baggage.checkInPieces, baggage.checkInWeightPerPiece)],
          ]
        : [['Allowance', 'Ask the airline']],
    ],
    [
      'Changes and refunds',
      fare.rules
        ? [
            ['Date change', changes(fare)],
            ['Refund', refund(fare)],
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
