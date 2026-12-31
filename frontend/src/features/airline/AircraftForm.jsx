import { Form, Formik } from 'formik'
import { Link, useNavigate, useParams } from 'react-router'
import { number, object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { SelectField } from '@/components/ui/SelectField'
import { useAirportsQuery } from '@/features/search/searchApi'
import { errorMessage, fieldErrors } from '@/lib/errors'

import { useAircraftQuery, useSaveAircraftMutation } from './airlineApi'
import { AIRCRAFT_STATUS, CABINS } from './labels'

/** An empty box is no number at all, not a wrong one. */
const whole = (message = 'Enter a whole number') =>
  number()
    .transform((value, typed) => (String(typed).trim() === '' ? undefined : value))
    .typeError(message)
    .integer(message)
const seats = () => whole().min(0, 'Not below 0').max(900, 'At most 900')

const schema = object({
  code: string()
    .trim()
    .uppercase()
    .required('Enter the registration')
    .matches(/^[A-Z0-9-]{2,10}$/, '2 to 10 letters, digits or dashes, e.g. VT-KSA'),
  manufacturer: string().trim().required('Enter the manufacturer').max(50, 'At most 50 characters'),
  model: string().trim().required('Enter the model').max(50, 'At most 50 characters'),
  economySeats: seats(),
  premiumEconomySeats: seats(),
  businessSeats: seats(),
  firstClassSeats: seats().test('some', 'Enter the seats of at least one cabin', (_, { parent }) =>
    CABINS.some(([field]) => parent[field] > 0),
  ),
  rangeKm: whole().positive('Above 0'),
  cruisingSpeedKmh: whole().positive('Above 0'),
  yearOfManufacture: whole()
    .min(1950, 'Not before 1950')
    .max(new Date().getFullYear(), 'Not in the future'),
  nextMaintenanceDate: string(),
  currentAirportId: string(),
  status: string(),
})

const FIELDS = Object.keys(schema.fields)

/** Adds an aircraft, or changes the one in the address. */
export function AircraftForm() {
  const { id } = useParams()
  const navigate = useNavigate()
  const fleet = useAircraftQuery(undefined, { skip: !id })
  const airports = useAirportsQuery()
  const [save, { error }] = useSaveAircraftMutation()
  const existing = id ? fleet.data?.find((aircraft) => String(aircraft.id) === id) : undefined

  if (id && fleet.isLoading) {
    return <div className="bg-panel h-80 animate-pulse rounded-lg" aria-busy />
  }
  if (id && !existing) {
    return (
      <PageMessage
        title={fleet.error ? 'The aircraft could not be loaded' : 'This aircraft is not in your fleet'}
        className="py-4"
        action={
          <Button asChild variant="secondary">
            <Link to="/airline/aircraft">All aircraft</Link>
          </Button>
        }
      >
        {fleet.error && errorMessage(fleet.error)}
      </PageMessage>
    )
  }

  const initial = Object.fromEntries(FIELDS.map((field) => [field, existing?.[field] ?? '']))
  // No seats is what an empty box says already.
  CABINS.forEach(([field]) => (initial[field] = existing?.[field] || ''))

  async function submit(values, { setErrors }) {
    const filled = Object.entries(schema.cast(values)).filter(([, value]) => value !== undefined && value !== '')
    const result = await save({ id: existing?.id, ...Object.fromEntries(filled) })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    } else {
      navigate('/airline/aircraft')
    }
  }

  return (
    <>
      <h1 className="text-3xl sm:text-4xl">{existing ? `Edit ${existing.code}` : 'Add aircraft'}</h1>
      <Formik initialValues={initial} validationSchema={schema} onSubmit={submit}>
        {({ isSubmitting }) => (
          <Form noValidate className="mt-8 flex flex-col gap-10">
            {error && <Notice tone="error">{errorMessage(error)}</Notice>}
            <fieldset className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
              <legend className="mb-4 text-xl font-extrabold">Aircraft</legend>
              <FormField
                name="code"
                label="Registration"
                maxLength={10}
                autoCapitalize="characters"
                inputClassName="font-data uppercase"
              />
              <FormField name="manufacturer" label="Manufacturer" />
              <FormField name="model" label="Model" />
              {existing ? (
                <SelectField name="status" label="Status">
                  {Object.entries(AIRCRAFT_STATUS).map(([value, { label }]) => (
                    <option key={value} value={value}>
                      {label}
                    </option>
                  ))}
                </SelectField>
              ) : (
                <FormField name="yearOfManufacture" label="Built in" optional inputMode="numeric" maxLength={4} />
              )}
            </fieldset>
            <fieldset className="grid grid-cols-2 gap-5 lg:grid-cols-4">
              <legend className="mb-4 text-xl font-extrabold">Seats in each cabin</legend>
              {CABINS.map(([field, label]) => (
                <FormField key={field} name={field} label={label} inputMode="numeric" maxLength={3} />
              ))}
            </fieldset>
            <fieldset className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
              <legend className="mb-4 text-xl font-extrabold">More about it</legend>
              <FormField name="rangeKm" label="Range in km" optional inputMode="numeric" maxLength={6} />
              <FormField name="cruisingSpeedKmh" label="Speed in km/h" optional inputMode="numeric" maxLength={4} />
              {existing && (
                <FormField name="yearOfManufacture" label="Built in" optional inputMode="numeric" maxLength={4} />
              )}
              <FormField name="nextMaintenanceDate" label="Next maintenance" optional type="date" />
              <SelectField name="currentAirportId" label="Where it is now">
                <option value="">Not set</option>
                {(airports.data ?? []).map((airport) => (
                  <option key={airport.id} value={airport.id}>
                    {airport.city.name} ({airport.iataCode})
                  </option>
                ))}
              </SelectField>
            </fieldset>
            <div className="flex flex-wrap gap-3">
              <Button type="submit" busy={isSubmitting}>
                {existing ? 'Save changes' : 'Add aircraft'}
              </Button>
              <Button asChild variant="secondary">
                <Link to="/airline/aircraft">Cancel</Link>
              </Button>
            </div>
          </Form>
        )}
      </Formik>
    </>
  )
}
