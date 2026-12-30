import { addDays, clock, day, daysLater, duration, flightNumber, money, plural, zonedTime } from './format'

test('flight times are shown as the clock at the airport', () => {
  expect(clock('2027-01-05T03:30:00')).toBe('03:30')
  expect(day('2027-01-05T00:10:00')).toMatch(/Tue,? 5 Jan/)
  expect(duration(125)).toBe('2 h 05 min')
})

test('days are counted by the calendar, also backwards over the date line', () => {
  expect(daysLater('2027-01-05T23:35:00', '2027-01-06T01:50:00')).toBe(1)
  expect(daysLater('2027-01-05T09:00:00', '2027-01-05T11:00:00')).toBe(0)
  expect(daysLater('2027-01-05T01:00:00', '2027-01-04T20:00:00')).toBe(-1)
  expect(addDays('2027-02-28', 1)).toBe('2027-03-01')
})

test('money leaves out empty paise and groups the Indian way', () => {
  expect(money(4287)).toBe('₹4,287')
  expect(money(138000.5)).toBe('₹1,38,000.50')
})

test('flight numbers and counts', () => {
  expect(flightNumber('M411')).toBe('M4 11')
  expect(plural(1, 'seat')).toBe('1 seat')
  expect(plural(2, 'seat')).toBe('2 seats')
})

test('a local time and its zone give one moment', () => {
  expect(zonedTime('2027-01-05T09:30:00', 'Asia/Kolkata')).toBe(Date.parse('2027-01-05T04:00:00Z'))
  expect(zonedTime('2027-07-05T09:30:00', 'Europe/London')).toBe(Date.parse('2027-07-05T08:30:00Z'))
})
