import { Field as FormikField } from 'formik'

import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { Select } from '@/components/ui/SelectField'
import { errorMessage } from '@/lib/errors'
import { flightNumber } from '@/lib/format'

/** The title of a section with the one thing to do there next to it. */
export function Title({ children, action }) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-3">
      <h1 className="text-3xl sm:text-4xl">{children}</h1>
      {action}
    </div>
  )
}

/** A list that did not load, with a way to ask again. */
export function Failed({ error, onRetry }) {
  return (
    <Notice tone="error">
      <p>{errorMessage(error)}</p>
      <Button variant="secondary" className="mt-3" onClick={onRetry}>
        Try again
      </Button>
    </Notice>
  )
}

export const Loading = () => <div className="bg-panel h-64 animate-pulse rounded-lg" />

/** A checkbox of the Formik form around it. */
export function Check({ name, children }) {
  return (
    <label className="flex min-h-10 cursor-pointer items-center gap-2.5 leading-snug">
      <FormikField type="checkbox" name={name} className="accent-sky size-5 shrink-0" />
      {children}
    </label>
  )
}

/** The flights of the airline in a select; which one is chosen lives in the address as ?flight=. */
export function FlightPicker({ flights, value, onChange, empty = 'Choose a flight' }) {
  return (
    <label className="flex max-w-xs flex-col gap-1.5 font-bold">
      Flight
      <Select value={value} className="font-normal" onChange={({ target }) => onChange(target.value)}>
        <option value="">{empty}</option>
        {flights.map((flight) => (
          <option key={flight.id} value={flight.id}>
            {flightNumber(flight.flightNumber)}, {flight.departureAirport.iataCode} to {flight.arrivalAirport.iataCode}
          </option>
        ))}
      </Select>
    </label>
  )
}
