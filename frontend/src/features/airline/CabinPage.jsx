import { Form, Formik } from 'formik'
import { Link, useNavigate, useParams } from 'react-router'
import { number, object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { Confirm } from '@/components/ui/Confirm'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { errorMessage, fieldErrors } from '@/lib/errors'

import { useAircraftQuery } from './airlineApi'
import { useCabinQuery, useDeleteCabinMutation, useSaveCabinMutation, useSeatMapQuery } from './cabinsApi'
import { CABIN_TYPE } from './labels'
import { Loading } from './parts'
import { SeatGrid } from './SeatGrid'
import { SeatMapForm } from './SeatMapForm'

const inches = (most) =>
  number()
    .transform((value, typed) => (String(typed).trim() === '' ? undefined : value))
    .typeError('Enter a whole number')
    .integer('Enter a whole number')
    .positive('Above 0')
    .max(most, `At most ${most}`)

const schema = object({
  description: string().trim().max(255, 'At most 255 characters'),
  seatPitchInches: inches(100),
  seatWidthInches: inches(50),
})

/** One cabin of an aircraft: what travelers read about it, and its seats. */
export function CabinPage() {
  const { id } = useParams()
  const cabin = useCabinQuery(id)
  const fleet = useAircraftQuery()
  const map = useSeatMapQuery(id)
  const aircraft = fleet.data?.find((one) => one.id === cabin.data?.aircraftId)

  if (cabin.isLoading || fleet.isLoading || map.isLoading) {
    return <Loading />
  }
  if (!cabin.data || cabin.error || !aircraft) {
    return (
      <PageMessage
        title="This cabin could not be loaded"
        className="py-4"
        action={
          <Button asChild variant="secondary">
            <Link to="/airline/cabins">All cabins</Link>
          </Button>
        }
      >
        {errorMessage(cabin.error ?? fleet.error)}
      </PageMessage>
    )
  }
  const { label, seats } = CABIN_TYPE[cabin.data.type]
  const seatMap = map.error ? undefined : map.data
  return (
    <>
      <p className="text-[0.9375rem]">
        <Link to={`/airline/cabins?aircraft=${aircraft.id}`} className="text-sky inline-block py-1 font-bold hover:underline">
          Cabins of {aircraft.code}
        </Link>
      </p>
      <h1 className="mt-2 text-3xl sm:text-4xl">
        {label} on <span className="font-data">{aircraft.code}</span>
      </h1>
      <div className="mt-8 grid gap-x-12 gap-y-10 lg:grid-cols-[minmax(0,1fr)_minmax(0,1fr)]">
        <div className="flex flex-col gap-10">
          <Details cabin={cabin.data} aircraft={aircraft} label={label} />
          <SeatMapForm key={seatMap?.id ?? 'new'} cabin={cabin.data} seatMap={seatMap} capacity={aircraft[seats]} />
        </div>
        <section aria-labelledby="seats-title">
          <h2 id="seats-title" className="text-xl">
            Seats
          </h2>
          {seatMap ? (
            <SeatGrid seatMap={seatMap} />
          ) : (
            <p className="text-muted mt-3">Create the seat map to see and change single seats here.</p>
          )}
        </section>
      </div>
    </>
  )
}

function Details({ cabin, aircraft, label }) {
  const navigate = useNavigate()
  const [save, { error, isSuccess }] = useSaveCabinMutation()
  const [remove, removal] = useDeleteCabinMutation()
  const initial = {
    description: cabin.description ?? '',
    seatPitchInches: cabin.seatPitchInches ?? '',
    seatWidthInches: cabin.seatWidthInches ?? '',
  }

  async function submit(values, { setErrors }) {
    const { description, seatPitchInches, seatWidthInches } = schema.cast(values)
    const result = await save({
      id: cabin.id,
      aircraftId: cabin.aircraftId,
      type: cabin.type,
      description: description || null,
      seatPitchInches: seatPitchInches ?? null,
      seatWidthInches: seatWidthInches ?? null,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    }
  }

  async function removeCabin() {
    const result = await remove(cabin.id)
    if (!result.error) {
      navigate(`/airline/cabins?aircraft=${aircraft.id}`)
    }
  }

  return (
    <Formik initialValues={initial} validationSchema={schema} onSubmit={submit}>
      {({ isSubmitting, dirty }) => (
        <Form noValidate>
          <fieldset className="grid gap-5 sm:grid-cols-2">
            <legend className="mb-4 text-xl font-extrabold">About the cabin</legend>
            <FormField
              name="description"
              label="Description"
              optional
              hint="One sentence travelers read next to the fares"
              className="sm:col-span-2"
            />
            <FormField name="seatPitchInches" label="Seat pitch in inches" optional inputMode="numeric" maxLength={3} />
            <FormField name="seatWidthInches" label="Seat width in inches" optional inputMode="numeric" maxLength={2} />
          </fieldset>
          {error && (
            <Notice tone="error" className="mt-5">
              {errorMessage(error)}
            </Notice>
          )}
          {isSuccess && !dirty && !error && (
            <Notice tone="success" className="mt-5">
              Saved.
            </Notice>
          )}
          <div className="mt-5 flex flex-wrap gap-3">
            <Button type="submit" variant="secondary" busy={isSubmitting}>
              Save details
            </Button>
            <Confirm
              title={`Delete ${label} on ${aircraft.code}?`}
              text="The cabin and its seat map are deleted. Departures that are already scheduled keep their seats."
              confirmLabel="Delete cabin"
              cancelLabel="Keep it"
              busy={removal.isLoading}
              error={removal.error}
              onConfirm={removeCabin}
            >
              <Button variant="quiet">Delete cabin</Button>
            </Confirm>
          </div>
        </Form>
      )}
    </Formik>
  )
}
