/**
 * Rows of a cabin for drawing: every row has all columns, with null where there is no seat and
 * 'aisle' between two aisle seats.
 */
export function toRows(seats) {
  const columns = new Map()
  for (const { columnLetter, type } of seats) {
    columns.set(columnLetter, columns.get(columnLetter) === 'AISLE' ? 'AISLE' : type)
  }
  const letters = [...columns.keys()].sort()
  const layout = letters.flatMap((letter, index) =>
    index > 0 && columns.get(letter) === 'AISLE' && columns.get(letters[index - 1]) === 'AISLE'
      ? ['aisle', letter]
      : [letter],
  )
  const rows = new Map()
  for (const seat of seats) {
    if (!rows.has(seat.rowNumber)) {
      rows.set(seat.rowNumber, new Map())
    }
    rows.get(seat.rowNumber).set(seat.columnLetter, seat)
  }
  return {
    layout,
    rows: [...rows.entries()]
      .sort(([a], [b]) => a - b)
      .map(([number, row]) => ({
        number,
        extraLegroom: [...row.values()].some((seat) => seat.extraLegroom),
        cells: layout.map((column) => (column === 'aisle' ? 'aisle' : (row.get(column) ?? null))),
      })),
  }
}

/** The next seat in a direction, over aisles and gaps. Returns null at the edge. */
export function neighbour(rows, seatId, key) {
  const [down, right] = { ArrowUp: [-1, 0], ArrowDown: [1, 0], ArrowLeft: [0, -1], ArrowRight: [0, 1] }[key]
  let y = rows.findIndex(({ cells }) => cells.some((cell) => cell?.id === seatId))
  let x = rows[y]?.cells.findIndex((cell) => cell?.id === seatId)
  while (rows[(y += down)] && (x += right) >= 0 && x < rows[y].cells.length) {
    if (rows[y].cells[x]?.id) {
      return rows[y].cells[x]
    }
  }
  return null
}
