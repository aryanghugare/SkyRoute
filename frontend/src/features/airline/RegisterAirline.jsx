import { Form, Formik } from 'formik'
import { object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { errorMessage, fieldErrors } from '@/lib/errors'

import { useRegisterAirlineMutation } from './airlineApi'

const code = () => string().trim().uppercase()
const link = () => string().trim().matches(/^(https?:\/\/\S+)?$/, 'Start with https://').max(255, 'This is too long')

const schema = object({
  name: string().trim().required('Enter the name of your airline').max(100, 'At most 100 characters'),
  country: string().trim().required('Enter the country').max(100, 'At most 100 characters'),
  iataCode: code().required('Enter the IATA code').matches(/^[A-Z0-9]{2}$/, 'Two letters or digits, e.g. K7'),
  icaoCode: code().required('Enter the ICAO code').matches(/^[A-Z]{3}$/, 'Three letters, e.g. KTR'),
  alliance: string().trim().max(50, 'At most 50 characters'),
  website: link(),
  supportEmail: string().trim().email('Enter a valid email'),
  supportPhone: string().trim().max(20, 'At most 20 characters'),
})

const EMPTY = {
  name: '',
  country: 'India',
  iataCode: '',
  icaoCode: '',
  alliance: '',
  website: '',
  supportEmail: '',
  supportPhone: '',
}

export function RegisterAirline() {
  const [register, { error }] = useRegisterAirlineMutation()

  async function submit(values, { setErrors }) {
    const filled = Object.entries(schema.cast(values)).filter(([, value]) => value)
    const result = await register(Object.fromEntries(filled))
    if (result.error) {
      setErrors(fieldErrors(result.error))
    }
  }

  return (
    <>
      <h1 className="text-3xl sm:text-4xl">Register your airline</h1>
      <p className="text-muted mt-3 max-w-prose">
        A SkyRoute admin looks at every new airline. Once yours is approved, you can add aircraft and sell flights.
      </p>
      <Formik initialValues={EMPTY} validationSchema={schema} onSubmit={submit}>
        {({ isSubmitting }) => (
          <Form noValidate className="mt-8 flex flex-col gap-10">
            {error && <Notice tone="error">{errorMessage(error)}</Notice>}
            <fieldset className="grid gap-5 sm:grid-cols-2">
              <legend className="mb-4 text-xl font-extrabold">Your airline</legend>
              <FormField name="name" label="Airline name" autoComplete="organization" />
              <FormField name="country" label="Country" autoComplete="country-name" />
              <FormField
                name="iataCode"
                label="IATA code"
                hint="Two characters, part of every flight number"
                maxLength={2}
                autoCapitalize="characters"
                inputClassName="font-data uppercase"
              />
              <FormField
                name="icaoCode"
                label="ICAO code"
                hint="Three letters"
                maxLength={3}
                autoCapitalize="characters"
                inputClassName="font-data uppercase"
              />
            </fieldset>
            <fieldset className="grid gap-5 sm:grid-cols-2">
              <legend className="mb-4 text-xl font-extrabold">Alliance and contact</legend>
              <FormField name="alliance" label="Alliance" optional hint="Travelers can filter by it" />
              <FormField name="website" label="Website" optional type="url" placeholder="https://" />
              <FormField name="supportEmail" label="Support email" optional type="email" />
              <FormField name="supportPhone" label="Support phone" optional type="tel" />
            </fieldset>
            <Button type="submit" size="lg" className="self-start max-sm:w-full" busy={isSubmitting}>
              Send for approval
            </Button>
          </Form>
        )}
      </Formik>
    </>
  )
}
