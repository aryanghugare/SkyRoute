const airport = (id, iataCode, city, name) => ({
  id,
  iataCode,
  name,
  timeZone: 'Asia/Kolkata',
  city: { name: city, countryName: 'India' },
})

export const DELHI = airport(1, 'DEL', 'Delhi', 'Indira Gandhi International')
export const MUMBAI = airport(2, 'BOM', 'Mumbai', 'Chhatrapati Shivaji Maharaj International')
export const PUNE = airport(3, 'PNQ', 'Pune', 'Pune International')
export const AIRPORTS = [MUMBAI, DELHI, PUNE]

export const flight = (id, changes = {}) => ({
  id,
  flightId: id,
  flightNumber: `K7${100 + id}`,
  airline: { id: 1, name: 'Kestrel Air' },
  aircraft: { model: 'A321neo' },
  departureAirport: DELHI,
  arrivalAirport: MUMBAI,
  departureTime: '2099-01-05T09:30:00',
  arrivalTime: '2099-01-05T11:45:00',
  durationMinutes: 135,
  availableSeats: 80,
  terminal: 'T1',
  lowestFare: { name: 'Saver', totalPrice: 5000, currency: 'INR' },
  ...changes,
})

export const pageOf = (content, totalElements = content.length) => ({
  content,
  page: 0,
  size: 20,
  totalElements,
  totalPages: Math.ceil(totalElements / 20),
})
