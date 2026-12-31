import { Form, Formik } from 'formik'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router'
import { object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { SelectField } from '@/components/ui/SelectField'
import { errorMessage, fieldErrors } from '@/lib/errors'
import { flightNumber, money } from '@/lib/format'
import { amount } from '@/lib/validation'

import { useCabinsQuery } from './cabinsApi'
import { BaggageForm, RulesForm } from './FareParts'
import { useFareQuery, useSaveFareMutation } from './faresApi'
import { useFlightsQuery } from './flightsApi'
import { BENEFITS, CABIN_TYPE, FARE_TYPE } from './labels'
import { Check, Loading } from './parts'

const schema = object({
  flightId: string().required('Choose the flight'),
  cabinClassId: string().required('Choose the cabin'),
  name: string().trim().required('Enter a name').max(50, 'At most 50 characters'),
  type: string().required(),
  baseFare: amount().required('Enter the base fare').moreThan(0, 'Above 0'),
  taxesAndFees: amount(),
  airlineFees: amount(),
})

/** Adds a fare, or changes the one in the address together with its rules and its baggage. */
export function FarePage() {
  const { id } = useParams()
  const fare = useFareQuery(id, { skip: !id })
  const flights = useFlightsQuery()

  if (flights.isLoading || (id && fare.isLoading)) {
    return <Loading />
  }
  if (id && (!fare.data || fare.error)) {
    return (
      <PageMessage
        title="This fare could not be loaded"
        className="py-4"
        action={
          <Button asChild variant="secondary">
            <Link to="/airline/fares">All fares</Link>
          </Button>
        }
      >
        {errorMessage(fare.error)}
      </PageMessage>
    )
  }
  const existing = id ? fare.data : undefined
  const flight = flights.data?.find((one) => one.id === existing?.flightId)
  return (
    <>
      <h1 className="text-3xl sm:text-4xl">
        {existing ? `${existing.name}${flight ? ` on ${flightNumber(flight.flightNumber)}` : ''}` : 'Add fare'}
      </h1>
      <FareForm key={existing?.id ?? 'new'} fare={existing} flights={flights.data ?? []} />
      {existing && (
        <div className="border-line mt-10 grid gap-x-12 gap-y-10 border-t pt-10 lg:grid-cols-2">
          <RulesForm key={existing.rules?.id ?? 'new'} fare={existing} />
          <BaggageForm key={existing.baggagePolicy?.id ?? 'new'} fare={existing} />
        </div>
      )}
    </>
  )
}

function FareForm({ fare, flights }) {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const [save, { error, isSuccess }] = useSaveFareMutation()
  const asked = params.get('flight')
  const initial = {
    flightId: String(fare?.flightId ?? (flights.some((flight) => String(flight.id) === asked) ? asked : '')),
    cabinClassId: String(fare?.cabinClassId ?? ''),
    name: fare?.name ?? '',
    type: fare?.type ?? 'STANDARD',
    baseFare: fare?.baseFare ?? '',
    taxesAndFees: fare?.taxesAndFees || '',
    airlineFees: fare?.airlineFees || '',
    benefits: Object.fromEntries(BENEFITS.map(([field]) => [field, Boolean(fare?.benefits?.[field])])),
  }

  async function submit(values, { setErrors }) {
    const cast = schema.cast(values)
    const result = await save({
      id: fare?.id,
      flightId: Number(values.flightId),
      cabinClassId: Number(values.cabinClassId),
      name: cast.name,
      type: values.type,
      baseFare: cast.baseFare,
      taxesAndFees: cast.taxesAndFees ?? 0,
      airlineFees: cast.airlineFees ?? 0,
      benefits: values.benefits,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    } else if (!fare) {
      // Rules and baggage belong to a fare that exists, so they come next.
      navigate(`/airline/fares/${result.data.id}`, { replace: true })
    }
  }

  return (
    <Formik initialValues={initial} validationSchema={schema} onSubmit={submit}>
      {({ values, isSubmitting, dirty }) => {
        const total = ['baseFare', 'taxesAndFees', 'airlineFees'].reduce((sum, field) => sum + (Number(values[field]) || 0), 0)
        return (
          <Form noValidate className="mt-8 flex flex-col gap-10">
            <fieldset className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
              <legend className="mb-4 text-xl font-extrabold">Fare</legend>
              {fare ? (
                <FormField name="name" label="Name" className="sm:col-span-2" />
              ) : (
                <>
                  <SelectField name="flightId" label="Flight">
                    <option value="">Choose</option>
                    {flights.map((flight) => (
                      <option key={flight.id} value={flight.id}>
                        {flightNumber(flight.flightNumber)}, {flight.departureAirport.iataCode} to{' '}
                        {flight.arrivalAirport.iataCode}
                      </option>
                    ))}
                  </SelectField>
                  <CabinField flight={flights.find((flight) => String(flight.id) === values.flightId)} />
                  <FormField name="name" label="Name" hint="E.g. Saver or Flex" />
                </>
              )}
              <SelectField name="type" label="Kind">
                {Object.entries(FARE_TYPE).map(([value, label]) => (
                  <option key={value} value={value}>
                    {label}
                  </option>
                ))}
              </SelectField>
              {fare && (
                <p className="text-muted self-end pb-3">
                  {CABIN_TYPE[fare.cabinClass].label}. Flight and cabin of a fare stay as they are.
                </p>
              )}
            </fieldset>
            <fieldset className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
              <legend className="mb-4 text-xl font-extrabold">Price for one traveler, in ₹</legend>
              <FormField name="baseFare" label="Base fare" inputMode="decimal" />
              <FormField name="taxesAndFees" label="Taxes and fees" optional inputMode="decimal" />
              <FormField name="airlineFees" label="Airline fees" optional inputMode="decimal" />
              <p className="self-end pb-2" aria-live="polite">
                <span className="text-muted block text-[0.9375rem]">Travelers pay</span>
                <span className="font-data text-xl font-bold">{money(total)}</span>
              </p>
            </fieldset>
            <fieldset>
              <legend className="mb-3 text-xl font-extrabold">What is included</legend>
              <div className="grid gap-x-6 sm:grid-cols-2 lg:grid-cols-4">
                {BENEFITS.map(([field, label]) => (
                  <Check key={field} name={`benefits.${field}`}>
                    {label}
                  </Check>
                ))}
              </div>
            </fieldset>
            {error && <Notice tone="error">{errorMessage(error)}</Notice>}
            {fare && isSuccess && !dirty && !error && <Notice tone="success">Saved.</Notice>}
            <div className="flex flex-wrap gap-3">
              <Button type="submit" busy={isSubmitting}>
                {fare ? 'Save fare' : 'Add fare'}
              </Button>
              <Button asChild variant="secondary">
                <Link to="/airline/fares">{fare ? 'All fares' : 'Cancel'}</Link>
              </Button>
            </div>
          </Form>
        )
      }}
    </Formik>
  )
}

/** The cabins of the aircraft that flies the chosen flight. */
function CabinField({ flight }) {
  const { data: cabins, isFetching } = useCabinsQuery(flight?.aircraftId, { skip: !flight })
  return (
    <SelectField name="cabinClassId" label="Cabin">
      <option value="">{!flight ? 'Choose the flight first' : isFetching ? 'Loading' : 'Choose'}</option>
      {flight &&
        (cabins ?? []).map((cabin) => (
          <option key={cabin.id} value={cabin.id}>
            {CABIN_TYPE[cabin.type].label}
          </option>
        ))}
    </SelectField>
  )
}
