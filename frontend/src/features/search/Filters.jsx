import { Field } from '@/components/ui/Field'
import { Select } from '@/components/ui/SelectField'
import { money } from '@/lib/format'

import { DAY_PARTS, priceLimits } from './resultFilters'

const choiceStyle = 'flex min-h-9 cursor-pointer items-center gap-3 max-lg:min-h-11'
const markStyle = 'accent-sky size-5 shrink-0 cursor-pointer'

/** What can be chosen comes from the flights of this route and day, so no choice is there for nothing. */
export function Filters({ filters, options, onChange }) {
  const { airlines, alliances, prices, currency } = options
  const limits = priceLimits(prices)
  if (filters.maxPrice && !limits.includes(filters.maxPrice)) {
    limits.push(filters.maxPrice)
    limits.sort((a, b) => a - b)
  }

  function toggle(id) {
    const chosen = filters.airlines
    onChange({ airlines: chosen.includes(id) ? chosen.filter((other) => other !== id) : [...chosen, id] })
  }

  return (
    <div className="flex flex-col gap-7">
      {airlines.length > 1 && (
        <fieldset>
          <legend className="mb-2 font-bold">Airlines</legend>
          {airlines.map(({ id, name }) => (
            <label key={id} className={choiceStyle}>
              <input
                type="checkbox"
                className={markStyle}
                checked={filters.airlines.includes(id)}
                onChange={() => toggle(id)}
              />
              {name}
            </label>
          ))}
        </fieldset>
      )}
      <DayPart name="departs" label="Departure" value={filters.departs} onChange={onChange} />
      <DayPart name="arrives" label="Arrival" value={filters.arrives} onChange={onChange} />
      {limits.length > 0 && (
        <Field id="maxPrice" label="Highest price per traveler">
          {(a11y) => (
            <Select
              {...a11y}
              value={filters.maxPrice ?? ''}
              onChange={(event) => onChange({ maxPrice: event.target.value })}
            >
              <option value="">Any price</option>
              {limits.map((limit) => (
                <option key={limit} value={limit}>
                  Up to {money(limit, currency)}
                </option>
              ))}
            </Select>
          )}
        </Field>
      )}
      {alliances.length > 0 && (
        <Field id="alliance" label="Alliance">
          {(a11y) => (
            <Select {...a11y} value={filters.alliance} onChange={(event) => onChange({ alliance: event.target.value })}>
              <option value="">Any alliance</option>
              {alliances.map((alliance) => (
                <option key={alliance}>{alliance}</option>
              ))}
            </Select>
          )}
        </Field>
      )}
    </div>
  )
}

function DayPart({ name, label, value, onChange }) {
  return (
    <fieldset>
      <legend className="mb-2 font-bold">{label}</legend>
      {[['', ['Any time']], ...Object.entries(DAY_PARTS)].map(([part, [title, hours]]) => (
        <label key={part} className={choiceStyle}>
          <input
            type="radio"
            name={name}
            className={markStyle}
            checked={value === part}
            onChange={() => onChange({ [name]: part })}
          />
          <span>
            {title} {hours && <span className="text-muted text-[0.9375rem]">{hours}</span>}
          </span>
        </label>
      ))}
    </fieldset>
  )
}
