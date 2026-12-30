import { Minus, Plus } from 'lucide-react'

import { Field } from '@/components/ui/Field'
import { Select } from '@/components/ui/SelectField'
import { money } from '@/lib/format'

import { travelerName } from './draft'

const price = (amount, currency) => (amount > 0 ? money(amount, currency) : 'Free')

export function ExtrasStep({ draft, meals, extras, currency, onChange, children }) {
  const { travelers, mealIds } = draft
  const included = extras.filter(({ includedInFare }) => includedInFare)
  const onSale = extras.filter(({ includedInFare }) => !includedInFare)
  return (
    <div className="flex flex-col gap-10">
      {meals.length > 0 && (
        <section>
          <h2 className="text-xl">Meals</h2>
          <div className="mt-4 grid gap-5 sm:grid-cols-2">
            {travelers.map((traveler, index) => {
              const chosen = meals.find(({ id }) => id === mealIds[index])
              return (
                <Field
                  key={index}
                  id={`meal-${index}`}
                  label={travelerName(traveler, index)}
                  hint={chosen && [chosen.mealType, chosen.dietaryInfo].filter(Boolean).join('. ')}
                >
                  {(a11y) => (
                    <Select
                      {...a11y}
                      value={mealIds[index] ?? ''}
                      onChange={({ target }) =>
                        onChange({
                          mealIds: mealIds.map((id, other) => (other === index ? Number(target.value) || null : id)),
                        })
                      }
                    >
                      <option value="">No meal</option>
                      {meals.map((meal) => (
                        <option key={meal.id} value={meal.id}>
                          {meal.name}, {price(meal.price, currency)}
                        </option>
                      ))}
                    </Select>
                  )}
                </Field>
              )
            })}
          </div>
        </section>
      )}
      {onSale.length > 0 && (
        <section>
          <h2 className="text-xl">Extras</h2>
          <ul className="border-line mt-4 border-t">
            {onSale.map((extra) => (
              <Extra
                key={extra.id}
                extra={extra}
                currency={currency}
                quantity={draft.extras[extra.id] ?? 0}
                onChange={(quantity) => onChange({ extras: { ...draft.extras, [extra.id]: quantity } })}
              />
            ))}
          </ul>
        </section>
      )}
      {included.length > 0 && (
        <p>
          <span className="font-bold">Already in your fare:</span> {included.map(({ name }) => name).join(', ')}
        </p>
      )}
      {meals.length + extras.length === 0 && (
        <p className="text-muted">The airline offers no meals or extras on this flight.</p>
      )}
      {children}
    </div>
  )
}

function Extra({ extra, currency, quantity, onChange }) {
  const stepStyle =
    'border-control text-sky hover:bg-sky-soft flex size-11 items-center justify-center rounded-md border disabled:opacity-40'
  return (
    <li className="border-line flex flex-wrap items-center justify-between gap-x-8 gap-y-3 border-b py-4">
      <div className="min-w-56 flex-1">
        <h3 className="text-[1.0625rem]">
          {extra.name} <span className="font-data font-normal">{price(extra.price, currency)}</span>
        </h3>
        {extra.description && <p className="text-muted mt-1 leading-snug">{extra.description}</p>}
        {extra.coverages?.length > 0 && (
          <p className="text-muted mt-1 text-[0.9375rem] leading-snug">
            Pays for:{' '}
            {extra.coverages.map(({ name, coverageAmount }) => `${name} up to ${money(coverageAmount, currency)}`).join('; ')}
          </p>
        )}
      </div>
      <div className="flex items-center gap-2" role="group" aria-label={extra.name}>
        <button
          type="button"
          className={stepStyle}
          aria-label={`One ${extra.name} less`}
          disabled={quantity === 0}
          onClick={() => onChange(quantity - 1)}
        >
          <Minus className="size-5" aria-hidden />
        </button>
        <output className="font-data w-8 text-center font-bold">{quantity}</output>
        <button
          type="button"
          className={stepStyle}
          aria-label={`One ${extra.name} more`}
          disabled={quantity >= extra.maxQuantity}
          onClick={() => onChange(quantity + 1)}
        >
          <Plus className="size-5" aria-hidden />
        </button>
      </div>
    </li>
  )
}
