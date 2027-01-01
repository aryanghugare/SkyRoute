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

import { useAllCitiesQuery, useSaveAirportMutation } from './adminApi'

/** Every time zone this browser knows, e.g. Asia/Kolkata. Flight times are on the clock of the airport. */
const TIME_ZONES = Intl.supportedValuesOf?.('timeZone') ?? ['UTC']

const degrees = (limit) =>
  number()
    .transform((value, original) => (String(original).trim() === '' ? undefined : value))
    .typeError('Enter a number, e.g. 18.58')
    .min(-limit, `Between -${limit} and ${limit}`)
    .max(limit, `Between -${limit} and ${limit}`)

const schema = object({
  iataCode: string()
    .trim()
    .uppercase()
    .required('Enter the code')
    .matches(/^[A-Z]{3}$/, 'Three letters, e.g. PNQ'),
  name: string().trim().required('Enter the name').max(255, 'At most 255 characters'),
  cityId: string().required('Choose the city'),
  timeZone: string().required('Choose the time zone'),
  street: string().trim().max(255, 'At most 255 characters'),
  postalCode: string().trim().max(20, 'At most 20 characters'),
  latitude: degrees(90),
  longitude: degrees(180),
})

const text = (value) => (value === null || value === undefined ? '' : String(value))

/** Adds an airport, or changes the one in the address. */
export function AirportForm() {
  const { id } = useParams()
  const navigate = useNavigate()
  const airports = useAirportsQuery(undefined, { skip: !id })
  const cities = useAllCitiesQuery()
  const [save, { error }] = useSaveAirportMutation()
  const existing = id ? airports.data?.find((airport) => String(airport.id) === id) : undefined

  if (id && airports.isLoading) {
    return <div className="bg-panel h-80 animate-pulse rounded-lg" aria-busy />
  }
  if (id && !existing) {
    return (
      <PageMessage
        title={airports.error ? 'The airport could not be loaded' : 'There is no such airport'}
        className="py-4"
        action={
          <Button asChild variant="secondary">
            <Link to="/admin/airports">All airports</Link>
          </Button>
        }
      >
        {airports.error && errorMessage(airports.error)}
      </PageMessage>
    )
  }

  const initial = {
    iataCode: existing?.iataCode ?? '',
    name: existing?.name ?? '',
    cityId: text(existing?.city.id),
    timeZone: existing?.timeZone ?? '',
    street: existing?.street ?? '',
    postalCode: existing?.postalCode ?? '',
    latitude: text(existing?.latitude),
    longitude: text(existing?.longitude),
  }

  async function submit(values, { setErrors }) {
    const cast = schema.cast(values)
    const result = await save({
      id: existing?.id,
      iataCode: cast.iataCode,
      name: cast.name,
      cityId: Number(cast.cityId),
      timeZone: cast.timeZone,
      street: cast.street || null,
      postalCode: cast.postalCode || null,
      latitude: cast.latitude ?? null,
      longitude: cast.longitude ?? null,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    } else {
      navigate('/admin/airports')
    }
  }

  return (
    <>
      <h1 className="text-3xl sm:text-4xl">{existing ? `Edit ${existing.iataCode}` : 'Add airport'}</h1>
      {cities.data?.length === 0 && (
        <Notice className="mt-6">
          <p>An airport belongs to a city, and there is no city yet.</p>
          <Button asChild variant="secondary" className="mt-3">
            <Link to="/admin/cities/new">Add city</Link>
          </Button>
        </Notice>
      )}
      <Formik initialValues={initial} validationSchema={schema} onSubmit={submit}>
        {({ isSubmitting }) => (
          <Form noValidate className="mt-8 flex max-w-3xl flex-col gap-10">
            {(error ?? cities.error) && <Notice tone="error">{errorMessage(error ?? cities.error)}</Notice>}
            <fieldset className="grid gap-5 sm:grid-cols-2">
              <legend className="mb-4 text-xl font-extrabold">Airport</legend>
              <FormField
                name="iataCode"
                label="IATA code"
                hint="The three letters on a baggage tag"
                maxLength={3}
                autoCapitalize="characters"
                inputClassName="font-data uppercase"
              />
              <FormField name="name" label="Name" />
              <SelectField name="cityId" label="City">
                <option value="">Choose a city</option>
                {(cities.data ?? []).map((city) => (
                  <option key={city.id} value={city.id}>
                    {city.name}, {city.countryName}
                  </option>
                ))}
              </SelectField>
              <SelectField name="timeZone" label="Time zone">
                <option value="">Choose a time zone</option>
                {existing && !TIME_ZONES.includes(existing.timeZone) && <option>{existing.timeZone}</option>}
                {TIME_ZONES.map((zone) => (
                  <option key={zone}>{zone}</option>
                ))}
              </SelectField>
            </fieldset>
            <fieldset className="grid gap-5 sm:grid-cols-2">
              <legend className="mb-4 text-xl font-extrabold">Where it is</legend>
              <FormField name="street" label="Street" optional />
              <FormField name="postalCode" label="Postal code" optional maxLength={20} />
              <FormField name="latitude" label="Latitude" optional hint="North is positive, e.g. 18.58" inputMode="decimal" />
              <FormField name="longitude" label="Longitude" optional hint="East is positive, e.g. 73.92" inputMode="decimal" />
            </fieldset>
            <div className="flex flex-wrap gap-3">
              <Button type="submit" busy={isSubmitting}>
                {existing ? 'Save changes' : 'Add airport'}
              </Button>
              <Button asChild variant="secondary">
                <Link to="/admin/airports">Cancel</Link>
              </Button>
            </div>
          </Form>
        )}
      </Formik>
    </>
  )
}
