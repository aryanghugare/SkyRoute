import { neighbour, toRows } from './seatMap'

const TYPES = { A: 'WINDOW', B: 'MIDDLE', C: 'AISLE', D: 'AISLE', E: 'MIDDLE', F: 'WINDOW' }
const seat = (rowNumber, columnLetter) => ({
  id: rowNumber * 10 + 'ABCDEF'.indexOf(columnLetter),
  rowNumber,
  columnLetter,
  type: TYPES[columnLetter],
  extraLegroom: rowNumber === 5,
})

test('seats become rows with an aisle, and missing seats stay empty', () => {
  const { layout, rows } = toRows([..."FEDCBA"].map((letter) => seat(5, letter)).concat(seat(4, 'A'), seat(4, 'F')))
  expect(layout).toEqual(['A', 'B', 'C', 'aisle', 'D', 'E', 'F'])
  expect(rows.map(({ number }) => number)).toEqual([4, 5])
  expect(rows[0].cells.map((cell) => cell?.id ?? cell)).toEqual([40, null, null, 'aisle', null, null, 45])
})

test('arrow keys jump over the aisle and gaps and stop at the edge', () => {
  const { rows } = toRows([seat(4, 'C'), seat(4, 'D'), seat(6, 'C')])
  expect(neighbour(rows, 42, 'ArrowRight').id).toBe(43)
  expect(neighbour(rows, 42, 'ArrowDown').id).toBe(62)
  expect(neighbour(rows, 42, 'ArrowLeft')).toBeNull()
})
