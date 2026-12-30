import { CABINS } from '@/features/search/trip'
import { bagsText } from '@/lib/fareText'
import { calendarDate, clock, daysLater, duration, flightNumber } from '@/lib/format'

const INK = '#101d33'
const MUTED = '#51607a'
const SKY = '#1b54c8'
const LINE = '#d3dcea'
const LEFT = 18
const RIGHT = 192

/** The fonts of a PDF have no rupee sign, so amounts are written as INR 6,335. */
const amount = (value, currency) =>
  `${currency} ${new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 }).format(value)}`

/** The e-ticket of a booking as one PDF on A4. The library is loaded when the first ticket is saved. */
export async function createTicket(booking) {
  const { jsPDF } = await import('jspdf')
  const pdf = new jsPDF()
  const { flight, fare } = booking

  const text = (value, x, y, { size = 10, bold = false, color = INK, ...options } = {}) => {
    pdf.setFont('helvetica', bold ? 'bold' : 'normal').setFontSize(size).setTextColor(color)
    pdf.text(String(value), x, y, options)
  }
  const rule = (y) => pdf.setDrawColor(LINE).setLineWidth(0.3).line(LEFT, y, RIGHT, y)

  pdf.setProperties({ title: `SkyRoute e-ticket ${booking.reference}` })
  pdf.setFillColor(SKY).rect(0, 0, 210, 26, 'F')
  text('SkyRoute', LEFT, 17, { size: 20, bold: true, color: '#ffffff' })
  text('E-ticket', RIGHT, 17, { size: 14, color: '#ffffff', align: 'right' })

  text('Booking', LEFT, 40, { color: MUTED })
  text(booking.reference, LEFT, 48, { size: 18, bold: true })
  text(`Booked on ${calendarDate(booking.confirmedAt.slice(0, 10))}`, RIGHT, 48, { color: MUTED, align: 'right' })
  rule(55)

  // The route: both ends with a line between them.
  const end = (code, city, time, x, align) => {
    text(code, x, 69, { size: 24, bold: true, align })
    text(city, x, 76, { color: MUTED, align })
    text(clock(time), x, 87, { size: 18, bold: true, align })
    text(calendarDate(time.slice(0, 10)), x, 93, { color: MUTED, align })
  }
  end(flight.departureAirportCode, flight.departureCity, flight.departureTime, LEFT, 'left')
  end(flight.arrivalAirportCode, flight.arrivalCity, flight.arrivalTime, RIGHT, 'right')
  pdf.setDrawColor(SKY).setLineWidth(0.7).line(72, 66, 138, 66)
  pdf.setFillColor(SKY).circle(72, 66, 1.5, 'F')
  pdf.setFillColor('#d2381b').circle(138, 66, 1.5, 'F')
  text(duration(flight.durationMinutes), 105, 73, { color: MUTED, align: 'center' })
  if (daysLater(flight.departureTime, flight.arrivalTime) > 0) {
    text('Arrives on a later day', 105, 87, { color: MUTED, align: 'center' })
  }
  rule(100)

  const facts = [
    ['Flight', flightNumber(flight.flightNumber)],
    ['Airline', flight.airlineName],
    ['Cabin', CABINS[booking.cabinClass]],
    ['Terminal', flight.departureTerminal ?? 'See the screens'],
    ['Gate', flight.departureGate ?? 'See the screens'],
  ]
  facts.forEach(([label, value], index) => {
    const x = LEFT + index * 36
    text(label, x, 109, { color: MUTED })
    text(value, x, 115, { bold: true, maxWidth: 33 })
  })
  rule(125)

  let y = 135
  /** Starts a new page when the next block would run over the end of this one. */
  const room = (height) => {
    if (y + height > 280) {
      pdf.addPage()
      y = 22
    }
  }

  text('Traveler', LEFT, y, { color: MUTED })
  text('Ticket number', 118, y, { color: MUTED })
  text('Seat', RIGHT, y, { color: MUTED, align: 'right' })
  y += 8
  for (const passenger of booking.passengers) {
    const name = pdf.setFont('helvetica', 'bold').setFontSize(12).splitTextToSize(`${passenger.lastName}, ${passenger.firstName}`, 94)
    room(name.length * 5 + 6)
    text(name.join('\n'), LEFT, y, { size: 12, bold: true })
    text(passenger.ticketNumber, 118, y, { size: 12 })
    text(passenger.seatNumber, RIGHT, y, { size: 12, bold: true, align: 'right' })
    y += name.length * 5 + 1
    rule(y)
    y += 7
  }

  const extras = booking.items.map(({ name, quantity }) => (quantity > 1 ? `${name} x ${quantity}` : name)).join(', ')
  const bags = fare.baggagePolicy
  const notes = [
    ['Fare', `${fare.name}, ${amount(booking.totalAmount, booking.currency)} paid`],
    bags && ['Cabin bag', bagsText(bags.cabinPieces, bags.cabinWeightPerPiece)],
    bags && ['Checked bag', bagsText(bags.checkInPieces, bags.checkInWeightPerPiece)],
    extras && ['Extras', extras],
    ['Contact', `${booking.contactEmail}, ${booking.contactPhone}`],
    ['At the airport', 'Bring the ID or passport whose name is on this ticket. All times are local.'],
  ].filter(Boolean)
  y += 3
  for (const [label, value] of notes) {
    const lines = pdf.setFont('helvetica', 'normal').setFontSize(10).splitTextToSize(value, 130)
    room(lines.length * 5 + 2)
    text(label, LEFT, y, { color: MUTED })
    text(lines.join('\n'), 62, y)
    y += lines.length * 5 + 2
  }
  room(12)
  text('SkyRoute is a portfolio project. This is not a real ticket.', LEFT, 287, { size: 9, color: MUTED })
  return pdf
}

export async function downloadTicket(booking) {
  ;(await createTicket(booking)).save(`SkyRoute-${booking.reference}.pdf`)
}
