import { Form, Formik } from 'formik'
import { Link, useNavigate, useParams } from 'react-router'
import { object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { SelectField } from '@/components/ui/SelectField'
import { COUNTRIES } from '@/lib/countries'
import { errorMessage, fieldErrors } from '@/lib/errors'

import { useAllCitiesQuery, useSaveCityMutation } from './adminApi'

const schema = object({
  name: string().trim().required('Enter the name').max(100, 'At most 100 characters'),
  cityCode: string()
    .trim()
    .uppercase()
    .required('Enter the code')
    .matches(/^[A-Z0-9]{2,10}$/, '2 to 10 letters or digits, e.g. PNQ'),
  countryCode: string().required('Choose the country'),
  regionCode: string()
    .trim()
    .uppercase()
    .matches(/^([A-Z0-9-]{1,10})?$/, 'Up to 10 letters, digits or dashes, e.g. MH'),
})

const COUNTRY_NAME = Object.fromEntries(COUNTRIES)

/** Adds a city, or changes the one in the address. */
export function CityForm() {
  const { id } = useParams()
  const navigate = useNavigate()
  const cities = useAllCitiesQuery(undefined, { skip: !id })
  const [save, { error }] = useSaveCityMutation()
  const existing = id ? cities.data?.find((city) => String(city.id) === id) : undefined

  if (id && cities.isLoading) {
    return <div className="bg-panel h-80 animate-pulse rounded-lg" aria-busy />
  }
  if (id && !existing) {
    return (
      <PageMessage
        title={cities.error ? 'The city could not be loaded' : 'There is no such city'}
        className="py-4"
        action={
          <Button asChild variant="secondary">
            <Link to="/admin/cities">All cities</Link>
          </Button>
        }
      >
        {cities.error && errorMessage(cities.error)}
      </PageMessage>
    )
  }

  const initial = {
    name: existing?.name ?? '',
    cityCode: existing?.cityCode ?? '',
    countryCode: existing?.countryCode ?? '',
    regionCode: existing?.regionCode ?? '',
  }

  async function submit(values, { setErrors }) {
    const cast = schema.cast(values)
    const result = await save({
      id: existing?.id,
      name: cast.name,
      cityCode: cast.cityCode,
      countryCode: cast.countryCode,
      // A country that is not in the list keeps the name it was saved with.
      countryName: COUNTRY_NAME[cast.countryCode] ?? existing?.countryName,
      regionCode: cast.regionCode || null,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    } else {
      navigate('/admin/cities')
    }
  }

  return (
    <>
      <h1 className="text-3xl sm:text-4xl">{existing ? `Edit ${existing.name}` : 'Add city'}</h1>
      <Formik initialValues={initial} validationSchema={schema} onSubmit={submit}>
        {({ isSubmitting }) => (
          <Form noValidate className="mt-8 flex max-w-3xl flex-col gap-6">
            {error && <Notice tone="error">{errorMessage(error)}</Notice>}
            <div className="grid gap-5 sm:grid-cols-2">
              <FormField name="name" label="Name" />
              <FormField
                name="cityCode"
                label="City code"
                hint="Often the code of its main airport"
                maxLength={10}
                autoCapitalize="characters"
                inputClassName="font-data uppercase"
              />
              <SelectField name="countryCode" label="Country">
                <option value="">Choose a country</option>
                {existing && !COUNTRY_NAME[existing.countryCode] && (
                  <option value={existing.countryCode}>{existing.countryName}</option>
                )}
                {COUNTRIES.map(([code, name]) => (
                  <option key={code} value={code}>
                    {name}
                  </option>
                ))}
              </SelectField>
              <FormField
                name="regionCode"
                label="Region code"
                optional
                hint="State or province, e.g. MH"
                maxLength={10}
                autoCapitalize="characters"
                inputClassName="font-data uppercase"
              />
            </div>
            <div className="flex flex-wrap gap-3">
              <Button type="submit" busy={isSubmitting}>
                {existing ? 'Save changes' : 'Add city'}
              </Button>
              <Button asChild variant="secondary">
                <Link to="/admin/cities">Cancel</Link>
              </Button>
            </div>
          </Form>
        )}
      </Formik>
    </>
  )
}
