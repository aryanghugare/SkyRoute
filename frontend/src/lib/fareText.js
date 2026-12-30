import { money, plural } from './format'

const until = (count, unit) => (count ? ` until ${plural(count, unit)} before departure` : '')

export const bagsText = (pieces, weight) =>
  pieces ? `${plural(pieces, 'bag')}${weight ? `, ${pieces > 1 ? 'each ' : ''}up to ${weight} kg` : ''}` : 'Not included'

export function changesText({ rules, benefits, currency }) {
  if (!rules?.changeable) {
    return benefits?.freeDateChange ? 'Free' : 'Not possible'
  }
  const free = benefits?.freeDateChange || !rules.changeFee
  return `${free ? 'Free' : `For ${money(rules.changeFee, currency)}`}${until(rules.changeDeadlineHours, 'hour')}`
}

export function refundText({ rules, currency }) {
  if (!rules?.refundable) {
    return 'Not possible'
  }
  const fee = rules.cancellationFee ? `Minus a fee of ${money(rules.cancellationFee, currency)}` : 'In full'
  return `${fee}${until(rules.refundDeadlineDays, 'day')}`
}
