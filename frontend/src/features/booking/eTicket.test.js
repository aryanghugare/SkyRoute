import { createTicket } from './eTicket'

const passenger = (index) => ({
  firstName: 'Asha',
  lastName: `Rao ${index}`,
  seatNumber: `${index}A`,
  ticketNumber: `826123456789${index}`,
})

const booking = (passengers) => ({
  reference: 'QX7K2M',
  confirmedAt: '2099-01-01T10:00:00Z',
  cabinClass: 'ECONOMY',
  flight: {
    flightNumber: 'K7101',
    airlineName: 'Kestrel Air',
    departureAirportCode: 'DEL',
    departureCity: 'Delhi',
    departureTime: '2099-01-05T09:30:00',
    arrivalAirportCode: 'BOM',
    arrivalCity: 'Mumbai',
    arrivalTime: '2099-01-05T11:45:00',
    durationMinutes: 135,
  },
  fare: { name: 'Saver', baggagePolicy: { cabinPieces: 1, cabinWeightPerPiece: 7, checkInPieces: 0 } },
  passengers: Array.from({ length: passengers }, (_, index) => passenger(index + 1)),
  items: Array.from({ length: 12 }, (_, index) => ({ name: `Extra number ${index}`, quantity: 2 })),
  totalAmount: 6335,
  currency: 'INR',
  contactEmail: 'asha@example.com',
  contactPhone: '+919876543210',
})

test('the ticket shows the trip, every traveler and the price', async () => {
  const text = (await createTicket(booking(9))).output()
  for (const part of ['QX7K2M', 'DEL', 'BOM', '09:30', 'K7 101', '8261234567891', '8261234567899', 'INR 6,335 paid']) {
    expect(text).toContain(part)
  }
})
