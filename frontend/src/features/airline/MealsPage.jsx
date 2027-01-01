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
import { amount } from '@/lib/validation'

import { useFlightsQuery } from './flightsApi'
import { Failed, FlightPicker, Loading, Title } from './parts'
import {
  useDeleteFlightMealMutation,
  useDeleteMealMutation,
  useFlightMealsQuery,
  useMealsQuery,
  useSaveFlightMealMutation,
} from './serviceApi'

/** The menu of the airline, and which of its meals each flight sells. */
export function MealsPage() {
  const [params, setParams] = useSearchParams()
  const flightId = params.get('flight') ?? ''
  const { data: meals, error, isLoading, refetch } = useMealsQuery()
  const { data: flights } = useFlightsQuery()
  const flight = flights?.find(({ id }) => String(id) === flightId)
  return (
    <>
      <Title
        action={
          <Button asChild>
            <Link to="/airline/meals/new">Add meal</Link>
          </Button>
        }
      >
        Meals
      </Title>
      <section className="mt-8" aria-labelledby="menu-title" aria-busy={isLoading}>
        <h2 id="menu-title" className="text-xl">
          Menu
        </h2>
        {error && <Failed error={error} onRetry={refetch} />}
        {isLoading && <Loading />}
        {meals?.length === 0 && (
          <PageMessage title="No meals yet" className="py-4">
            Add the meals you serve, then choose which flights sell them.
          </PageMessage>
        )}
        {meals?.length > 0 && (
          <ul className="border-line mt-3 border-t">
            {meals.map((meal) => (
              <MealRow key={meal.id} meal={meal} />
            ))}
          </ul>
        )}
      </section>

      {meals?.length > 0 && (
        <section className="mt-12" aria-labelledby="served-title">
          <h2 id="served-title" className="text-xl">
            On a flight
          </h2>
          <p className="text-muted mt-1 mb-4 max-w-prose">
            A flight sells the meals you put on it, each at its own price. Travelers choose one while they book.
          </p>
          <FlightPicker
            flights={flights ?? []}
            value={flightId}
            onChange={(id) => setParams(id ? { flight: id } : {}, { replace: true })}
          />
          {flight && <Served key={flight.id} flight={flight} meals={meals} />}
        </section>
      )}
    </>
  )
}

function MealRow({ meal }) {
  const [remove, { error, isLoading }] = useDeleteMealMutation()
  return (
    <li className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-4 lg:grid-cols-[5rem_minmax(0,1fr)_7rem_auto]">
      <span className="font-data font-bold">{meal.code}</span>
      <span className="max-lg:order-2 max-lg:col-span-2">
        <span className="font-bold">{meal.name}</span>
        <span className="text-muted text-[0.9375rem]">
          {' '}
          {[meal.mealType, meal.dietaryInfo].filter(Boolean).join(', ')}
        </span>
      </span>
      <span className="max-lg:order-1">
        <Badge tone={meal.available ? 'good' : 'quiet'}>{meal.available ? 'Served' : 'Paused'}</Badge>
      </span>
      <span className="flex gap-2 max-lg:order-3 max-lg:col-span-2 max-lg:mt-1">
        <Button asChild variant="secondary" className="h-10 px-4">
          <Link to={`/airline/meals/${meal.id}`} aria-label={`Edit ${meal.name}`}>
            Edit
          </Link>
        </Button>
        <Confirm
          title={`Delete ${meal.name}?`}
          text="It leaves your menu. Take it off your flights first; bookings that include it keep it."
          confirmLabel="Delete"
          cancelLabel="Keep it"
          busy={isLoading}
          error={error}
          onConfirm={() => remove(meal.id)}
        >
          <Button variant="quiet" className="h-10 px-4" aria-label={`Delete ${meal.name}`}>
            Delete
          </Button>
        </Confirm>
      </span>
    </li>
  )
}

const schema = object({
  mealId: string().required('Choose a meal'),
  price: amount().required('Enter the price'),
})

/** The meals one flight sells, and the form that puts another one on it. */
function Served({ flight, meals }) {
  const { data: served, error, isLoading, refetch } = useFlightMealsQuery(flight.id)
  const [save, saving] = useSaveFlightMealMutation()
  const left = meals.filter((meal) => !served?.some(({ mealId }) => mealId === meal.id))
  const number = flightNumber(flight.flightNumber)

  async function submit(values, { setErrors, resetForm }) {
    const { mealId, price } = schema.cast(values)
    const result = await save({ flightId: flight.id, mealId: Number(mealId), price, available: true })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    } else {
      resetForm()
    }
  }

  return (
    <div className="mt-6" aria-busy={isLoading}>
      {error && <Failed error={error} onRetry={refetch} />}
      {served?.length === 0 && <p className="text-muted">{number} sells no meals yet.</p>}
      {served?.length > 0 && (
        <ul className="border-line border-t">
          {served.map((item) => (
            <ServedRow key={item.id} item={item} number={number} />
          ))}
        </ul>
      )}
      {served && left.length > 0 && (
        <Formik initialValues={{ mealId: '', price: '' }} validationSchema={schema} onSubmit={submit}>
          {({ isSubmitting }) => (
            <Form noValidate className="mt-6">
              <fieldset className="grid items-start gap-x-5 gap-y-4 sm:grid-cols-[minmax(0,20rem)_10rem]">
                <legend className="mb-3 font-extrabold">Put a meal on {number}</legend>
                <SelectField name="mealId" label="Meal">
                  <option value="">Choose a meal</option>
                  {left.map((meal) => (
                    <option key={meal.id} value={meal.id}>
                      {meal.name}
                    </option>
                  ))}
                </SelectField>
                <FormField name="price" label="Price ₹" inputMode="decimal" />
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

function ServedRow({ item, number }) {
  const [save, saving] = useSaveFlightMealMutation()
  const [remove, removal] = useDeleteFlightMealMutation()
  const { id, flightId, mealId, price, available } = item
  return (
    <li className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-3 sm:grid-cols-[minmax(0,1fr)_7rem_6rem_auto]">
      <span className="font-bold">{item.name}</span>
      <span className="font-data font-bold sm:text-right">{money(price)}</span>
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
            aria-label={`${available ? 'Hide' : 'Show'} ${item.name} on ${number}`}
            onClick={() => save({ id, flightId, mealId, price, available: !available })}
          >
            {available ? 'Hide' : 'Show'}
          </Button>
          <Button
            variant="quiet"
            className="h-10 px-4"
            busy={removal.isLoading}
            aria-label={`Take ${item.name} off ${number}`}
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
