import { Form, Formik } from 'formik'
import { Link, useNavigate, useOutletContext, useParams } from 'react-router'
import { object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { SelectField } from '@/components/ui/SelectField'
import { useAirportsQuery } from '@/features/search/searchApi'
import { errorMessage, fieldErrors } from '@/lib/errors'

import { useAircraftQuery } from './airlineApi'
import { useFlightsQuery, useSaveFlightMutation } from './flightsApi'
import { Loading } from './parts'

const schema = object({
  digits: string()
    .trim()
    .required('Enter the number')
    .matches(/^\d{1,4}$/, 'Up to 4 digits, e.g. 101'),
  aircraftId: string().required('Choose the aircraft'),
  departureAirportId: string().required('Choose where it leaves'),
  arrivalAirportId: string()
    .required('Choose where it lands')
    .test('other', 'Choose a different airport', (value, { parent }) => value !== parent.departureAirportId),
})

/** Adds a flight, or changes the one in the address. */
export function FlightForm() {
  const { id } = useParams()
  const airline = useOutletContext()
  const navigate = useNavigate()
  const flights = useFlightsQuery(undefined, { skip: !id })
  const fleet = useAircraftQuery()
  const airports = useAirportsQuery()
  const [save, { error }] = useSaveFlightMutation()
  const existing = id ? flights.data?.find((flight) => String(flight.id) === id) : undefined

  if (fleet.isLoading || airports.isLoading || (id && flights.isLoading)) {
    return <Loading />
  }
  if (id && !existing) {
    return (
      <PageMessage
        title={flights.error ? 'The flight could not be loaded' : 'This flight is not one of yours'}
        className="py-4"
        action={
          <Button asChild variant="secondary">
            <Link to="/airline/flights">All flights</Link>
          </Button>
        }
      >
        {flights.error && errorMessage(flights.error)}
      </PageMessage>
    )
  }
  // A retired aircraft stays selectable only on the flight that already has it.
  const usable = (fleet.data ?? []).filter(({ id, status }) => status === 'ACTIVE' || id === existing?.aircraftId)
  if (usable.length === 0) {
    return (
      <PageMessage
        title="Add an aircraft first"
        className="py-4"
        action={
          <Button asChild>
            <Link to="/airline/aircraft/new">Add aircraft</Link>
          </Button>
        }
      >
        Every flight is flown by one of your aircraft in service.
      </PageMessage>
    )
  }

  const initial = {
    digits: existing?.flightNumber.slice(2) ?? '',
    aircraftId: String(existing?.aircraftId ?? (usable.length === 1 ? usable[0].id : '')),
    departureAirportId: String(existing?.departureAirport.id ?? ''),
    arrivalAirportId: String(existing?.arrivalAirport.id ?? ''),
  }

  async function submit({ digits, ...values }, { setErrors }) {
    const result = await save({
      id: existing?.id,
      flightNumber: airline.iataCode + digits.trim(),
      aircraftId: Number(values.aircraftId),
      departureAirportId: Number(values.departureAirportId),
      arrivalAirportId: Number(values.arrivalAirportId),
    })
    if (result.error) {
      const { flightNumber, ...others } = fieldErrors(result.error)
      setErrors({ ...others, digits: flightNumber })
    } else {
      navigate('/airline/flights')
    }
  }

  const airportOptions = (airports.data ?? []).map((airport) => (
    <option key={airport.id} value={airport.id}>
      {airport.city.name} ({airport.iataCode})
    </option>
  ))

  return (
    <>
      <h1 className="text-3xl sm:text-4xl">{existing ? `Edit ${existing.flightNumber}` : 'Add flight'}</h1>
      <Formik initialValues={initial} validationSchema={schema} onSubmit={submit}>
        {({ isSubmitting }) => (
          <Form noValidate className="mt-8 flex flex-col gap-8">
            {error && <Notice tone="error">{errorMessage(error)}</Notice>}
            <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
              <FormField
                name="digits"
                label="Flight number"
                hint={`Travelers see ${airline.iataCode} and this number`}
                inputMode="numeric"
                maxLength={4}
                inputClassName="font-data"
              />
              <SelectField name="aircraftId" label="Aircraft">
                <option value="">Choose</option>
                {usable.map((aircraft) => (
                  <option key={aircraft.id} value={aircraft.id}>
                    {aircraft.code}, {aircraft.model}
                  </option>
                ))}
              </SelectField>
              <SelectField name="departureAirportId" label="From">
                <option value="">Choose</option>
                {airportOptions}
              </SelectField>
              <SelectField name="arrivalAirportId" label="To">
                <option value="">Choose</option>
                {airportOptions}
              </SelectField>
            </div>
            <div className="flex flex-wrap gap-3">
              <Button type="submit" busy={isSubmitting}>
                {existing ? 'Save changes' : 'Add flight'}
              </Button>
              <Button asChild variant="secondary">
                <Link to="/airline/flights">Cancel</Link>
              </Button>
            </div>
          </Form>
        )}
      </Formik>
    </>
  )
}
