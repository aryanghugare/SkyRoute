import { Form, Formik } from 'formik'
import { Link, useSearchParams } from 'react-router'
import { object, string } from 'yup'

import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Confirm } from '@/components/ui/Confirm'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { SelectField } from '@/components/ui/SelectField'
import { errorMessage, fieldErrors } from '@/lib/errors'
import { flightNumber, money } from '@/lib/format'
import { amount, whole } from '@/lib/validation'

import { useCabinsQuery } from './cabinsApi'
import { useFlightsQuery } from './flightsApi'
import { CABIN_TYPE, EXTRA_TYPE } from './labels'
import { Check, Failed, FlightPicker, Loading, Title } from './parts'
import {
  useDeleteExtraMutation,
  useDeleteFlightExtraMutation,
  useExtrasCatalogQuery,
  useFlightExtrasQuery,
  useSaveFlightExtraMutation,
} from './serviceApi'

/** What the airline sells on top of a seat, and which cabin of which flight sells it. */
export function ExtrasPage() {
  const [params, setParams] = useSearchParams()
  const flightId = params.get('flight') ?? ''
  const { data: extras, error, isLoading, refetch } = useExtrasCatalogQuery()
  const { data: flights } = useFlightsQuery()
  const flight = flights?.find(({ id }) => String(id) === flightId)
  return (
    <>
      <Title
        action={
          <Button asChild>
            <Link to="/airline/extras/new">Add extra</Link>
          </Button>
        }
      >
        Extras
      </Title>
      <section className="mt-8" aria-labelledby="catalog-title" aria-busy={isLoading}>
        <h2 id="catalog-title" className="text-xl">
          What you sell
        </h2>
        {error && <Failed error={error} onRetry={refetch} />}
        {isLoading && <Loading />}
        {extras?.length === 0 && (
          <PageMessage title="No extras yet" className="py-4">
            Add extra bags, insurance, special services or upgrades, then choose which flights sell them.
          </PageMessage>
        )}
        {extras?.length > 0 && (
          <ul className="border-line mt-3 border-t">
            {extras.map((extra) => (
              <ExtraRow key={extra.id} extra={extra} />
            ))}
          </ul>
        )}
      </section>

      {extras?.length > 0 && (
        <section className="mt-12" aria-labelledby="sold-title">
          <h2 id="sold-title" className="text-xl">
            On a flight
          </h2>
          <p className="text-muted mt-1 mb-4 max-w-prose">
            An extra is sold per cabin, so business can include what economy pays for.
          </p>
          <FlightPicker
            flights={flights ?? []}
            value={flightId}
            onChange={(id) => setParams(id ? { flight: id } : {}, { replace: true })}
          />
          {flight && <Sold key={flight.id} flight={flight} extras={extras} />}
        </section>
      )}
    </>
  )
}

function ExtraRow({ extra }) {
  const [remove, { error, isLoading }] = useDeleteExtraMutation()
  return (
    <li className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-4 lg:grid-cols-[minmax(0,1fr)_9rem_auto]">
      <span className="max-lg:order-2 max-lg:col-span-2">
        <span className="font-bold">{extra.name}</span>
        {extra.description && <span className="text-muted block text-[0.9375rem]">{extra.description}</span>}
      </span>
      <span className="max-lg:order-1">
        <Badge tone={extra.type === 'TRAVEL_PROTECTION' ? 'todo' : 'quiet'}>{EXTRA_TYPE[extra.type]}</Badge>
      </span>
      <span className="flex gap-2 max-lg:order-3 max-lg:col-span-2 max-lg:mt-1">
        <Button asChild variant="secondary" className="h-10 px-4">
          <Link to={`/airline/extras/${extra.id}`} aria-label={`Edit ${extra.name}`}>
            Edit
          </Link>
        </Button>
        <Confirm
          title={`Delete ${extra.name}?`}
          text="You can no longer sell it. Take it off your flights first; bookings that include it keep it."
          confirmLabel="Delete"
          cancelLabel="Keep it"
          busy={isLoading}
          error={error}
          onConfirm={() => remove(extra.id)}
        >
          <Button variant="quiet" className="h-10 px-4" aria-label={`Delete ${extra.name}`}>
            Delete
          </Button>
        </Confirm>
      </span>
    </li>
  )
}

const schema = object({
  ancillaryId: string().required('Choose an extra'),
  cabinClassId: string().required('Choose a cabin'),
  price: amount().when('includedInFare', { is: false, then: (price) => price.required('Enter the price') }),
  maxQuantity: whole().min(1, 'At least 1').max(20, 'At most 20'),
})

/** The extras the cabins of one flight sell, and the form that adds another one. */
function Sold({ flight, extras }) {
  const { data: sold, error, isLoading, refetch } = useFlightExtrasQuery(flight.id)
  const { data: cabins } = useCabinsQuery(flight.aircraftId)
  const [save, saving] = useSaveFlightExtraMutation()
  const number = flightNumber(flight.flightNumber)
  const cabinId = (type) => cabins?.find((cabin) => cabin.type === type)?.id

  async function submit(values, { setErrors, resetForm }) {
    const cast = schema.cast(values)
    const result = await save({
      flightId: flight.id,
      ancillaryId: Number(cast.ancillaryId),
      cabinClassId: Number(cast.cabinClassId),
      price: values.includedInFare ? 0 : cast.price,
      maxQuantity: cast.maxQuantity ?? 1,
      includedInFare: values.includedInFare,
      available: true,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    } else {
      resetForm()
    }
  }

  return (
    <div className="mt-6" aria-busy={isLoading}>
      {error && <Failed error={error} onRetry={refetch} />}
      {sold?.length === 0 && <p className="text-muted">{number} sells no extras yet.</p>}
      {sold?.length > 0 && (
        <ul className="border-line border-t">
          {sold.map((item) => (
            <SoldRow key={item.id} item={item} number={number} cabinClassId={cabinId(item.cabinClass)} />
          ))}
        </ul>
      )}
      {sold && cabins?.length === 0 && (
        <Notice className="mt-6">The aircraft of {number} has no cabins yet. Set them up under Cabins first.</Notice>
      )}
      {sold && cabins?.length > 0 && (
        <Formik
          initialValues={{ ancillaryId: '', cabinClassId: '', price: '', maxQuantity: '', includedInFare: false }}
          validationSchema={schema}
          onSubmit={submit}
        >
          {({ isSubmitting, values }) => (
            <Form noValidate className="mt-6">
              <fieldset className="grid items-start gap-x-5 gap-y-4 sm:grid-cols-2 lg:grid-cols-[minmax(0,1fr)_12rem_9rem_9rem]">
                <legend className="mb-3 font-extrabold">Sell an extra on {number}</legend>
                <SelectField name="ancillaryId" label="Extra">
                  <option value="">Choose an extra</option>
                  {extras.map((extra) => (
                    <option key={extra.id} value={extra.id}>
                      {extra.name}
                    </option>
                  ))}
                </SelectField>
                <SelectField name="cabinClassId" label="Cabin">
                  <option value="">Choose a cabin</option>
                  {cabins.map((cabin) => (
                    <option key={cabin.id} value={cabin.id}>
                      {CABIN_TYPE[cabin.type].label}
                    </option>
                  ))}
                </SelectField>
                <FormField name="price" label="Price ₹" inputMode="decimal" disabled={values.includedInFare} />
                <FormField name="maxQuantity" label="Most per traveler" optional inputMode="numeric" maxLength={2} />
                <div className="sm:col-span-2 lg:col-span-4">
                  <Check name="includedInFare">Included in the fare, so travelers in this cabin do not pay for it</Check>
                </div>
              </fieldset>
              {saving.error && (
                <Notice tone="error" className="mt-4">
                  {errorMessage(saving.error)}
                </Notice>
              )}
              <Button type="submit" variant="secondary" className="mt-4" busy={isSubmitting}>
                Add to flight
              </Button>
            </Form>
          )}
        </Formik>
      )}
    </div>
  )
}

function SoldRow({ item, number, cabinClassId }) {
  const [save, saving] = useSaveFlightExtraMutation()
  const [remove, removal] = useDeleteFlightExtraMutation()
  const { id, flightId, ancillaryId, price, maxQuantity, includedInFare, available } = item
  const cabin = CABIN_TYPE[item.cabinClass].label
  return (
    <li className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-3 sm:grid-cols-[minmax(0,1fr)_7rem_6rem_auto]">
      <span>
        <span className="font-bold">{item.name}</span>
        <span className="text-muted block text-[0.9375rem]">
          {cabin}
          {maxQuantity > 1 && `, up to ${maxQuantity} per traveler`}
        </span>
      </span>
      <span className="font-data font-bold sm:text-right">{includedInFare ? 'Included' : money(price)}</span>
      {/* On a phone the badge and the buttons share one line below, so the name keeps the width. */}
      <span className="col-span-2 flex items-center justify-between gap-2 sm:contents">
        <span>
          <Badge tone={available ? 'good' : 'quiet'}>{available ? 'On sale' : 'Hidden'}</Badge>
        </span>
        <span className="flex gap-2">
          <Button
            variant="quiet"
            className="h-10 px-4"
            busy={saving.isLoading}
            disabled={!cabinClassId}
            aria-label={`${available ? 'Hide' : 'Show'} ${item.name} in ${cabin} on ${number}`}
            onClick={() =>
              save({ id, flightId, ancillaryId, cabinClassId, price, maxQuantity, includedInFare, available: !available })
            }
          >
            {available ? 'Hide' : 'Show'}
          </Button>
          <Button
            variant="quiet"
            className="h-10 px-4"
            busy={removal.isLoading}
            aria-label={`Take ${item.name} off ${cabin} on ${number}`}
            onClick={() => remove(id)}
          >
            Take off
          </Button>
        </span>
      </span>
      {(saving.error ?? removal.error) && (
        <Notice tone="error" className="col-span-full mt-1">
          {errorMessage(saving.error ?? removal.error)}
        </Notice>
      )}
    </li>
  )
}
