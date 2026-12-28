import { Form, Formik } from 'formik'
import { ArrowLeftRight, Search } from 'lucide-react'
import { useNavigate } from 'react-router'
import { object, ref, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { SelectField } from '@/components/ui/SelectField'
import { errorMessage } from '@/lib/errors'
import { calendarDay, plural } from '@/lib/format'

import { AirportField } from './AirportField'
import { useAirportsQuery } from './searchApi'
import { CABINS, MAX_TRAVELERS, tripPath } from './trip'

const schema = object({
  from: string().required('Choose where you start'),
  to: string()
    .required('Choose where you go')
    .notOneOf([ref('from')], 'Choose another airport than the start'),
  date: string()
    .required('Choose a date')
    .test('future', 'Choose today or later', (date) => !date || date >= calendarDay()),
})

export function SearchForm({ trip }) {
  const navigate = useNavigate()
  const { data: airports = [], error, isLoading, refetch } = useAirportsQuery()
  return (
    <Formik
      // A new trip in the address (back button, another day) fills the form again.
      key={JSON.stringify(trip)}
      initialValues={trip}
      validationSchema={schema}
      onSubmit={(values) => navigate(tripPath(values))}
    >
      {({ values, setValues }) => (
        <Form
          noValidate
          role="search"
          aria-label="Search flights"
          className="bg-page text-ink rounded-lg p-4 shadow-xl sm:p-6"
        >
          {error && (
            <Notice tone="error" className="mb-4">
              {errorMessage(error)}{' '}
              <button type="button" className="font-bold underline underline-offset-4" onClick={refetch}>
                Try again
              </button>
            </Notice>
          )}
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-[1.35fr_1.35fr_1fr_0.9fr_1fr]">
            <div className="relative grid gap-4 sm:col-span-2 sm:grid-cols-2 sm:gap-x-13">
              <AirportField name="from" label="From" airports={airports} hidden={values.to} disabled={isLoading} />
              <AirportField name="to" label="To" airports={airports} hidden={values.from} disabled={isLoading} />
              <button
                type="button"
                aria-label="Swap start and destination"
                title="Swap"
                className="border-control bg-page text-sky hover:bg-sky-soft absolute top-[5.4rem] right-0 z-10 flex size-10 items-center justify-center rounded-full border sm:top-9.5 sm:right-1/2 sm:translate-x-1/2"
                onClick={() => setValues({ ...values, from: values.to, to: values.from }, false)}
              >
                <ArrowLeftRight className="size-5 max-sm:rotate-90" aria-hidden />
              </button>
            </div>
            <FormField name="date" label="Date" type="date" min={calendarDay()} />
            <SelectField name="travelers" label="Travelers">
              {Array.from({ length: MAX_TRAVELERS }, (_, index) => (
                <option key={index} value={index + 1}>
                  {plural(index + 1, 'traveler')}
                </option>
              ))}
            </SelectField>
            <SelectField name="cabin" label="Cabin">
              {Object.entries(CABINS).map(([value, label]) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </SelectField>
          </div>
          <div className="mt-5 flex justify-end">
            <Button type="submit" size="lg" className="max-sm:w-full">
              <Search className="size-5" aria-hidden />
              Search flights
            </Button>
          </div>
        </Form>
      )}
    </Formik>
  )
}
