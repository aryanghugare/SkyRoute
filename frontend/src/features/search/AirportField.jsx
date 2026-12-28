import { useField } from 'formik'
import { useRef, useState } from 'react'

import { controlStyle, Field } from '@/components/ui/Field'
import { cn } from '@/lib/cn'

const nameOf = (airport) => (airport ? `${airport.city.name} (${airport.iataCode})` : '')

function matches(airport, text) {
  const words = [airport.city.name, airport.iataCode, airport.name, airport.city.countryName].join(' ').toLowerCase()
  return words.includes(text.trim().toLowerCase())
}

/** Type a city or a code and pick from the list. The form holds the airport code. */
export function AirportField({ name, label, airports, hidden, disabled }) {
  const [field, meta, form] = useField(name)
  const [text, setText] = useState(null) // null = not typing, show the chosen airport
  const [open, setOpen] = useState(false)
  const [active, setActive] = useState(0)
  const input = useRef(null)

  const chosen = airports.find((airport) => airport.iataCode === field.value)
  const options = airports.filter((airport) => airport.iataCode !== hidden && matches(airport, text ?? ''))

  function show() {
    setOpen(true)
    setActive(0)
  }

  function choose(airport) {
    form.setValue(airport.iataCode)
    setText(null)
    setOpen(false)
  }

  function leave() {
    // "del" is clear enough: if only one airport is left, take it.
    if (text?.trim() && options.length === 1) {
      form.setValue(options[0].iataCode)
    } else if (text !== null) {
      form.setValue('')
    }
    form.setTouched(true, false)
    setText(null)
    setOpen(false)
  }

  function onKeyDown(event) {
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault()
      if (!open) {
        show()
      } else if (options.length) {
        const step = event.key === 'ArrowDown' ? 1 : -1
        const next = (active + step + options.length) % options.length
        setActive(next)
        document.getElementById(`${name}-option-${next}`)?.scrollIntoView?.({ block: 'nearest' })
      }
    } else if (event.key === 'Enter' && open && options[active]) {
      event.preventDefault()
      choose(options[active])
    } else if (event.key === 'Escape' && open) {
      event.stopPropagation()
      setText(null)
      setOpen(false)
    }
  }

  return (
    <Field id={name} label={label} error={meta.touched ? meta.error : undefined} className="relative">
      {(a11y) => (
        <>
          <input
            {...a11y}
            ref={input}
            name={name}
            role="combobox"
            aria-expanded={open}
            aria-controls={`${name}-list`}
            aria-autocomplete="list"
            aria-activedescendant={open && options[active] ? `${name}-option-${active}` : undefined}
            autoComplete="off"
            placeholder="City or code"
            disabled={disabled}
            className={controlStyle}
            value={text ?? nameOf(chosen)}
            onFocus={(event) => {
              event.target.select()
              show()
            }}
            onClick={() => !open && show()}
            onChange={(event) => {
              setText(event.target.value)
              show()
            }}
            onKeyDown={onKeyDown}
            onBlur={leave}
          />
          {open && (
            <ul
              id={`${name}-list`}
              role="listbox"
              aria-label={label}
              className="bg-page border-line text-ink absolute top-full z-30 mt-1 max-h-80 w-full min-w-72 overflow-y-auto rounded-md border py-1 shadow-xl"
              // Keep the focus in the input while the list is scrolled or clicked.
              onMouseDown={(event) => event.preventDefault()}
            >
              {options.map((airport, index) => (
                <li
                  key={airport.id}
                  id={`${name}-option-${index}`}
                  role="option"
                  aria-selected={index === active}
                  className={cn('flex cursor-pointer items-center gap-3 px-3 py-2', index === active && 'bg-sky-soft')}
                  onMouseMove={() => index !== active && setActive(index)}
                  onClick={() => {
                    choose(airport)
                    input.current.focus()
                    setOpen(false)
                  }}
                >
                  <span className="font-data text-sky w-11 shrink-0 font-bold">{airport.iataCode}</span>
                  <span className="min-w-0">
                    <span className="block leading-snug font-bold">
                      {airport.city.name}, {airport.city.countryName}
                    </span>
                    <span className="text-muted block truncate text-[0.9375rem] leading-snug">{airport.name}</span>
                  </span>
                </li>
              ))}
              {options.length === 0 && (
                <li role="presentation" className="text-muted px-3 py-2">
                  No airport matches “{text}”.
                </li>
              )}
            </ul>
          )}
        </>
      )}
    </Field>
  )
}
