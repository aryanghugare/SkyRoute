import { Form, Formik } from 'formik'
import { Link, useNavigate, useParams } from 'react-router'
import { object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { SelectField } from '@/components/ui/SelectField'
import { errorMessage, fieldErrors } from '@/lib/errors'
import { day, flightNumber } from '@/lib/format'

import { useOwnDepartureQuery, useSaveDepartureMutation } from './flightsApi'
import { DEPARTURE_STATUS } from './labels'
import { Loading } from './parts'

/** Nothing can change after one of these. */
const FINAL = ['CANCELLED', 'COMPLETED']

const schema = object({
  departureTime: string().required('Enter when it leaves'),
  arrivalTime: string()
    .required('Enter when it lands')
    // Both are times at their own airport, so a flight to the west may land "before" it leaves.
    .test('near', 'More than two days from the departure', (value, { parent }) =>
      !value || !parent.departureTime ? true : Math.abs(new Date(value) - new Date(parent.departureTime)) < 2 * 86_400_000,
    ),
  status: string().required(),
  terminal: string().trim().max(10, 'At most 10 characters'),
  gate: string().trim().max(10, 'At most 10 characters'),
})

/** One departure: move it, say how it stands, cancel it. */
export function DepartureForm() {
  const { id } = useParams()
  const navigate = useNavigate()
  const { data: departure, error: loadError, isLoading } = useOwnDepartureQuery(id)
  const [save, { error }] = useSaveDepartureMutation()

  if (isLoading) {
    return <Loading />
  }
  const back = `/airline/departures${departure ? `?date=${departure.departureTime.slice(0, 10)}` : ''}`
  if (!departure) {
    return (
      <PageMessage
        title="This departure could not be loaded"
        className="py-4"
        action={
          <Button asChild variant="secondary">
            <Link to={back}>All departures</Link>
          </Button>
        }
      >
        {errorMessage(loadError)}
      </PageMessage>
    )
  }
  const closed = FINAL.includes(departure.status)
  const initial = {
    departureTime: departure.departureTime.slice(0, 16),
    arrivalTime: departure.arrivalTime.slice(0, 16),
    status: departure.status,
    terminal: departure.terminal ?? '',
    gate: departure.gate ?? '',
  }

  async function submit(values, { setErrors }) {
    const result = await save({
      id: departure.id,
      departureTime: values.departureTime,
      arrivalTime: values.arrivalTime,
      status: values.status,
      terminal: values.terminal.trim() || null,
      gate: values.gate.trim() || null,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    } else {
      navigate(`/airline/departures?date=${values.departureTime.slice(0, 10)}`)
    }
  }

  return (
    <>
      <h1 className="text-3xl sm:text-4xl">
        <span className="font-data">{flightNumber(departure.flightNumber)}</span> on {day(departure.departureTime)}
      </h1>
      <p className="text-muted mt-3">
        {departure.departureAirport.city.name} ({departure.departureAirport.iataCode}) to{' '}
        {departure.arrivalAirport.city.name} ({departure.arrivalAirport.iataCode}),{' '}
        {(departure.totalSeats ?? 0) - (departure.availableSeats ?? 0)} of {departure.totalSeats ?? 0} seats sold
      </p>
      {closed && (
        <Notice className="mt-6">
          This departure is {DEPARTURE_STATUS[departure.status].label.toLowerCase()} and can no longer be changed.
        </Notice>
      )}
      <Formik initialValues={initial} validationSchema={schema} onSubmit={submit}>
        {({ isSubmitting }) => (
          <Form noValidate className="mt-8 flex flex-col gap-8">
            {error && <Notice tone="error">{errorMessage(error)}</Notice>}
            <fieldset disabled={closed} className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
              <legend className="sr-only">Times, status and airport</legend>
              <FormField name="departureTime" label="Leaves" type="datetime-local" hint="Time at the airport it leaves" />
              <FormField name="arrivalTime" label="Lands" type="datetime-local" hint="Time at the airport it lands" />
              <SelectField name="status" label="Status">
                {Object.entries(DEPARTURE_STATUS).map(([value, { label }]) => (
                  <option key={value} value={value}>
                    {label}
                  </option>
                ))}
              </SelectField>
              <FormField name="terminal" label="Terminal" optional maxLength={10} />
              <FormField name="gate" label="Gate" optional maxLength={10} />
            </fieldset>
            <div className="flex flex-wrap gap-3">
              {!closed && (
                <Button type="submit" busy={isSubmitting}>
                  Save changes
                </Button>
              )}
              <Button asChild variant="secondary">
                <Link to={back}>{closed ? 'All departures' : 'Cancel'}</Link>
              </Button>
            </div>
          </Form>
        )}
      </Formik>
    </>
  )
}
