/** What a traveler has filled in so far. It lives only as long as the page: it can hold passport numbers. */
export const newDraft = (travelers, user) => ({
  fareId: null,
  travelers: Array.from({ length: travelers }, () => ({
    firstName: '',
    lastName: '',
    dateOfBirth: '',
    gender: '',
    nationality: '',
    passportNumber: '',
    wheelchair: false,
  })),
  contact: { name: user.fullName, email: user.email, phone: user.phone ?? '' },
  /** True once the first step was sent without errors. */
  travelersDone: false,
  /** One seat, and maybe a meal, per traveler in the same order. */
  seatIds: Array(travelers).fill(null),
  mealIds: Array(travelers).fill(null),
  /** id of an extra: how many of it. */
  extras: {},
})

export const STEPS = [
  { id: 'travelers', label: 'Travelers' },
  { id: 'seats', label: 'Seats' },
  { id: 'extras', label: 'Extras' },
  { id: 'review', label: 'Review and pay' },
]

/** The step in the address, or the first one before it that is not finished. */
export function openStep(wanted, draft) {
  const index = Math.max(
    0,
    STEPS.findIndex(({ id }) => id === wanted),
  )
  if (index > 0 && !draft.travelersDone) {
    return 0
  }
  return index > 1 && draft.seatIds.includes(null) ? 1 : index
}

export const travelerName = ({ firstName, lastName }, index) =>
  `${firstName} ${lastName}`.trim() || `Traveler ${index + 1}`

/** What the server gets. Empty answers are left out. */
export function toRequest({ departureId, fare, draft, price }) {
  return {
    flightInstanceId: departureId,
    fareId: fare.id,
    passengers: draft.travelers.map(({ nationality, passportNumber, ...traveler }, index) => ({
      ...traveler,
      nationality: nationality || undefined,
      passportNumber: passportNumber || undefined,
      seatInstanceId: draft.seatIds[index],
      flightMealId: draft.mealIds[index] ?? undefined,
    })),
    extras: Object.entries(draft.extras)
      .filter(([, quantity]) => quantity > 0)
      .map(([id, quantity]) => ({ flightCabinAncillaryId: Number(id), quantity })),
    contact: draft.contact,
    // Refused if a price has changed since it was shown.
    expectedTotal: price.total,
  }
}

/** Decimals add up wrong in JavaScript (0.1 + 0.2), so money is added in paise. */
const paise = (amount) => Math.round(amount * 100)
const sum = (amounts) => amounts.reduce((total, amount) => total + paise(amount), 0) / 100
const times = (amount, count) => (paise(amount) * count) / 100

/** The lines of the price, counted like the server does. The server refuses the booking if its total differs. */
export function priceOf({ fare, draft, seats = [], meals = [], extras = [] }) {
  const count = draft.travelers.length
  const chosenSeats = draft.seatIds.map((id) => seats.find((seat) => seat.id === id)).filter(Boolean)
  const lines = [{ label: `${fare.name} fare`, count, amount: times(fare.totalPrice, count) }]
  const seatTotal = sum(chosenSeats.map(({ surcharge }) => surcharge))
  if (seatTotal > 0) {
    lines.push({ label: 'Seats', amount: seatTotal })
  }
  for (const meal of meals) {
    const eaters = draft.mealIds.filter((id) => id === meal.id).length
    if (eaters > 0) {
      lines.push({ label: meal.name, count: eaters, amount: times(meal.price, eaters) })
    }
  }
  for (const extra of extras) {
    const quantity = draft.extras[extra.id] ?? 0
    if (quantity > 0) {
      lines.push({ label: extra.name, count: quantity, amount: times(extra.price, quantity) })
    }
  }
  return { lines, total: sum(lines.map(({ amount }) => amount)), currency: fare.currency }
}
