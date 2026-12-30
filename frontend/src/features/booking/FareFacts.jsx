import { bagsText, changesText, refundText } from '@/lib/fareText'

/** Bags, changes and refund of a fare in three short lines. */
export function FareFacts({ fare }) {
  const facts = [
    ['Cabin bag', fare.baggagePolicy && bagsText(fare.baggagePolicy.cabinPieces, fare.baggagePolicy.cabinWeightPerPiece)],
    [
      'Checked bag',
      fare.baggagePolicy && bagsText(fare.baggagePolicy.checkInPieces, fare.baggagePolicy.checkInWeightPerPiece),
    ],
    ['Date change', fare.rules && changesText(fare)],
    ['Refund', fare.rules && refundText(fare)],
  ].filter(([, text]) => text)
  return (
    <dl className="mt-3 flex flex-col gap-1.5 text-[0.9375rem] leading-snug">
      {facts.map(([label, text]) => (
        <div key={label}>
          <dt className="text-muted inline">{label}: </dt>
          <dd className="inline">{text}</dd>
        </div>
      ))}
    </dl>
  )
}
