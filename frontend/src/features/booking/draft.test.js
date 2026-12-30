import { newDraft, openStep, priceOf } from './draft'

const USER = { fullName: 'Asha Rao', email: 'asha@example.com', phone: null }

test('the price adds fares, seats, meals and extras without rounding errors', () => {
  const draft = { ...newDraft(3, USER), seatIds: [1, 2, null], mealIds: [7, 7, null], extras: { 9: 2 } }
  const { lines, total } = priceOf({
    draft,
    fare: { name: 'Saver', totalPrice: 1000.1, currency: 'INR' },
    seats: [
      { id: 1, surcharge: 0.2 },
      { id: 2, surcharge: 0 },
    ],
    meals: [{ id: 7, name: 'Wrap', price: 0.1 }],
    extras: [{ id: 9, name: 'Bag', price: 5 }],
  })
  expect(lines.map(({ label, amount }) => [label, amount])).toEqual([
    ['Saver fare', 3000.3],
    ['Seats', 0.2],
    ['Wrap', 0.2],
    ['Bag', 10],
  ])
  expect(total).toBe(3010.7)
})

test('a step opens only after the steps before it are finished', () => {
  const draft = newDraft(1, USER)
  expect(openStep('extras', draft)).toBe(0)
  expect(openStep('extras', { ...draft, travelersDone: true })).toBe(1)
  expect(openStep('extras', { ...draft, travelersDone: true, seatIds: [4] })).toBe(2)
  expect(openStep('nonsense', { ...draft, travelersDone: true })).toBe(0)
})
