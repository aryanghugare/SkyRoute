/** What a status means for the traveler: a label for lists, a title and a sentence for the page. */
const STATUS = {
  CONFIRMED: ['Booked', 'Your trip is booked', (b) => `Your tickets were sent to ${b.contactEmail}.`],
  COMPLETED: ['Flown', 'We hope you had a good flight', () => 'This trip is over.'],
  PENDING: ['Not paid', 'Pay to get your tickets', () => ''],
  EXPIRED: ['Expired', 'The time to pay is over', () => 'Nothing was charged and the seats are free again.'],
  CANCELLED: ['Cancelled', 'This booking is cancelled', () => 'Nothing was charged and the seats are free again.'],
  FAILED: ['Payment failed', 'The payment did not go through', () => 'You have no tickets for this trip.'],
}

export function statusOf(booking, secondsLeft = Math.max(0, new Date(booking.expiresAt) - Date.now())) {
  if (booking.refundDue) {
    return {
      label: 'Refund due',
      tone: 'bad',
      title: 'You get your money back',
      text: 'Your payment arrived too late: the booking had already ended. You have no tickets for this trip, and the full amount is due back to you.',
    }
  }
  const status = booking.status === 'PENDING' && secondsLeft <= 0 ? 'EXPIRED' : booking.status
  const [label, title, text] = STATUS[status]
  const tone = { CONFIRMED: 'good', COMPLETED: 'quiet', PENDING: 'todo' }[status] ?? 'bad'
  return { label, tone, title, text: text(booking) }
}
