/** Parts of the day as the search service divides them. */
export const DAY_PARTS = {
  MORNING: ['Morning', '06:00 to 12:00'],
  AFTERNOON: ['Afternoon', '12:00 to 18:00'],
  EVENING: ['Evening', '18:00 to 21:00'],
  NIGHT: ['Night', '21:00 to 06:00'],
}

/** Name in the address, words on the page, and what the search service understands. */
export const SORTS = {
  departure: { label: 'Earliest departure', query: { sortBy: 'DEPARTURE' } },
  latest: { label: 'Latest departure', query: { sortBy: 'DEPARTURE', descending: true } },
  price: { label: 'Lowest price', query: { sortBy: 'PRICE' } },
  arrival: { label: 'Earliest arrival', query: { sortBy: 'ARRIVAL' } },
  duration: { label: 'Shortest flight', query: { sortBy: 'DURATION' } },
}

const NAMES = ['airlines', 'alliance', 'departs', 'arrives', 'maxPrice']

/** The filters live in the address next to the trip. Anything unknown is ignored. */
export function readFilters(params) {
  const known = (value, map) => (Object.hasOwn(map, value ?? '') ? value : '')
  const whole = (value) => (/^[1-9]\d{0,8}$/.test(value ?? '') ? Number(value) : null)
  return {
    airlines: (params.get('airlines') ?? '').split(',').map(whole).filter(Boolean),
    alliance: params.get('alliance') ?? '',
    departs: known(params.get('departs'), DAY_PARTS),
    arrives: known(params.get('arrives'), DAY_PARTS),
    maxPrice: whole(params.get('maxPrice')),
    sort: known(params.get('sort'), SORTS) || 'departure',
    page: whole(params.get('page')) ?? 1,
  }
}

export const countFilters = (filters) =>
  NAMES.filter((name) => (Array.isArray(filters[name]) ? filters[name].length > 0 : filters[name])).length

/** The address with some filters changed. Every change except the page itself starts on page 1 again. */
export function withFilters(params, changes) {
  const next = new URLSearchParams(params)
  next.delete('page')
  for (const [name, value] of Object.entries(changes)) {
    if (value && String(value)) {
      next.set(name, String(value))
    } else {
      next.delete(name)
    }
  }
  return next
}

export const NO_FILTERS = Object.fromEntries(NAMES.map((name) => [name, null]))

export function toQuery(filters) {
  return {
    airlineIds: filters.airlines.length ? filters.airlines.join(',') : undefined,
    alliance: filters.alliance || undefined,
    departureWindow: filters.departs || undefined,
    arrivalWindow: filters.arrives || undefined,
    maxPrice: filters.maxPrice ?? undefined,
    page: filters.page - 1,
    ...SORTS[filters.sort].query,
  }
}

/** A few round limits between the cheapest and the most expensive flight: 5,000, 6,000, 7,000. */
export function priceLimits(prices) {
  const [low, high] = [Math.min(...prices), Math.max(...prices)]
  if (!(high > low)) {
    return []
  }
  const rough = (high - low) / 4
  const power = 10 ** Math.floor(Math.log10(rough))
  const step = Math.max(1, [1, 2, 5, 10].map((factor) => factor * power).find((size) => size >= rough))
  const limits = []
  for (let limit = Math.ceil(low / step) * step; limit < high; limit += step) {
    limits.push(limit)
  }
  return limits
}
