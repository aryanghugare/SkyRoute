import { Field as FormikField, Form, Formik } from 'formik'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { array, object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { SelectField } from '@/components/ui/SelectField'
import { errorMessage, fieldErrors } from '@/lib/errors'
import { addDays, calendarDay, flightNumber } from '@/lib/format'

import { useCreateScheduleMutation, useFlightsQuery } from './flightsApi'
import { DAYS, RECURRENCE } from './labels'
import { Loading } from './parts'

const schema = object({
  flightId: string().required('Choose the flight'),
  departureTime: string().required('Enter when it leaves'),
  arrivalTime: string().required('Enter when it lands'),
  arrivalDayOffset: string(),
  recurrenceType: string(),
  startDate: string()
    .required('Enter the first day')
    .test('ahead', 'Not in the past', (value) => !value || value >= calendarDay()),
  endDate: string().when('recurrenceType', {
    is: 'NONE',
    otherwise: (date) =>
      date
        .required('Enter the last day')
        .test('order', 'Not before the first day', (value, { parent }) => !value || value >= parent.startDate)
        .test('year', 'At most one year after the first day', (value, { parent }) =>
          !value || !parent.startDate ? true : value < addDays(parent.startDate, 365),
        ),
  }),
  operatingDays: array().when('recurrenceType', {
    is: 'CUSTOM',
    then: (days) => days.min(1, 'Choose at least one day'),
  }),
  terminal: string().trim().max(10, 'At most 10 characters'),
  gate: string().trim().max(10, 'At most 10 characters'),
})

/** Puts a flight on sale: one departure for every day the schedule covers. */
export function ScheduleForm() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const { data: flights, error: loadError, isLoading } = useFlightsQuery()
  const [create, { error }] = useCreateScheduleMutation()

  if (isLoading) {
    return <Loading />
  }
  const active = (flights ?? []).filter((flight) => flight.active)
  if (active.length === 0) {
    return (
      <PageMessage
        title={loadError ? 'Your flights could not be loaded' : 'Add a flight first'}
        className="py-4"
        action={
          <Button asChild>
            <Link to="/airline/flights/new">Add flight</Link>
          </Button>
        }
      >
        {loadError ? errorMessage(loadError) : 'A schedule belongs to one of your active flights.'}
      </PageMessage>
    )
  }

  const asked = params.get('flight')
  const initial = {
    flightId: active.some((flight) => String(flight.id) === asked) ? asked : '',
    departureTime: '',
    arrivalTime: '',
    arrivalDayOffset: '0',
    recurrenceType: 'DAILY',
    startDate: calendarDay(1),
    endDate: calendarDay(30),
    operatingDays: [],
    terminal: '',
    gate: '',
  }

  async function submit(values, { setErrors }) {
    const once = values.recurrenceType === 'NONE'
    const result = await create({
      flightId: Number(values.flightId),
      departureTime: values.departureTime,
      arrivalTime: values.arrivalTime,
      arrivalDayOffset: Number(values.arrivalDayOffset),
      recurrenceType: values.recurrenceType,
      startDate: values.startDate,
      endDate: once ? values.startDate : values.endDate,
      operatingDays: values.recurrenceType === 'CUSTOM' ? values.operatingDays : undefined,
      terminal: values.terminal.trim() || undefined,
      gate: values.gate.trim() || undefined,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    } else {
      navigate('/airline/schedules', { state: { created: result.data } })
    }
  }

  return (
    <>
      <h1 className="text-3xl sm:text-4xl">Add schedule</h1>
      <Formik initialValues={initial} validationSchema={schema} onSubmit={submit}>
        {({ values, errors, touched, isSubmitting }) => (
          <Form noValidate className="mt-8 flex flex-col gap-10">
            {error && <Notice tone="error">{errorMessage(error)}</Notice>}
            <fieldset className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
              <legend className="mb-4 text-xl font-extrabold">Flight and times</legend>
              <SelectField name="flightId" label="Flight">
                <option value="">Choose</option>
                {active.map((flight) => (
                  <option key={flight.id} value={flight.id}>
                    {flightNumber(flight.flightNumber)}, {flight.departureAirport.iataCode} to{' '}
                    {flight.arrivalAirport.iataCode}
                  </option>
                ))}
              </SelectField>
              <FormField name="departureTime" label="Leaves at" type="time" hint="Time at the airport it leaves" />
              <FormField name="arrivalTime" label="Lands at" type="time" hint="Time at the airport it lands" />
              <SelectField name="arrivalDayOffset" label="Lands on">
                <option value="0">The same day</option>
                <option value="1">The next day</option>
                <option value="2">Two days later</option>
                <option value="-1">The day before</option>
              </SelectField>
            </fieldset>
            <fieldset className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
              <legend className="mb-4 text-xl font-extrabold">Days</legend>
              <SelectField name="recurrenceType" label="How often">
                {Object.entries(RECURRENCE).map(([value, label]) => (
                  <option key={value} value={value}>
                    {label}
                  </option>
                ))}
              </SelectField>
              <FormField
                name="startDate"
                label={values.recurrenceType === 'NONE' ? 'Day' : 'First day'}
                type="date"
                hint={values.recurrenceType === 'WEEKLY' ? 'Flies on this weekday' : undefined}
              />
              {values.recurrenceType !== 'NONE' && <FormField name="endDate" label="Last day" type="date" />}
              {values.recurrenceType === 'CUSTOM' && (
                <div role="group" aria-labelledby="days-label" className="sm:col-span-2 lg:col-span-4">
                  <p id="days-label" className="font-bold">
                    Days of the week
                  </p>
                  <div className="mt-1.5 flex flex-wrap gap-x-5 gap-y-1">
                    {DAYS.map(([value, short]) => (
                      <label key={value} className="flex min-h-11 cursor-pointer items-center gap-2">
                        <FormikField type="checkbox" name="operatingDays" value={value} className="accent-sky size-5" />
                        {short}
                      </label>
                    ))}
                  </div>
                  {touched.operatingDays && errors.operatingDays && (
                    <p className="text-danger text-[0.9375rem] leading-snug">{errors.operatingDays}</p>
                  )}
                </div>
              )}
            </fieldset>
            <fieldset className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
              <legend className="mb-4 text-xl font-extrabold">At the airport</legend>
              <FormField name="terminal" label="Terminal" optional maxLength={10} />
              <FormField name="gate" label="Gate" optional maxLength={10} />
            </fieldset>
            <div className="flex flex-wrap gap-3">
              <Button type="submit" busy={isSubmitting}>
                Create departures
              </Button>
              <Button asChild variant="secondary">
                <Link to="/airline/schedules">Cancel</Link>
              </Button>
            </div>
          </Form>
        )}
      </Formik>
    </>
  )
}
