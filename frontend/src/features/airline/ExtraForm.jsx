import { Form, Formik } from 'formik'
import { Link, useNavigate, useParams } from 'react-router'
import { object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { SelectField } from '@/components/ui/SelectField'
import { errorMessage, fieldErrors } from '@/lib/errors'
import { money } from '@/lib/format'
import { amount } from '@/lib/validation'

import { COVERAGE_TYPE, EXTRA_TYPE } from './labels'
import {
  useCoveragesQuery,
  useDeleteCoverageMutation,
  useExtrasCatalogQuery,
  useSaveCoverageMutation,
  useSaveExtraMutation,
} from './serviceApi'

const schema = object({
  type: string().required('Choose what kind of extra it is'),
  name: string().trim().required('Enter the name').max(100, 'At most 100 characters'),
  description: string().trim().max(1000, 'At most 1000 characters'),
})

/** Adds an extra, or changes the one in the address. An insurance also lists what it covers. */
export function ExtraForm() {
  const { id } = useParams()
  const navigate = useNavigate()
  const catalog = useExtrasCatalogQuery(undefined, { skip: !id })
  const [save, { error }] = useSaveExtraMutation()
  const existing = id ? catalog.data?.find((extra) => String(extra.id) === id) : undefined

  if (id && catalog.isLoading) {
    return <div className="bg-panel h-80 animate-pulse rounded-lg" aria-busy />
  }
  if (id && !existing) {
    return (
      <PageMessage
        title={catalog.error ? 'The extra could not be loaded' : 'You do not sell this extra'}
        className="py-4"
        action={
          <Button asChild variant="secondary">
            <Link to="/airline/extras">All extras</Link>
          </Button>
        }
      >
        {catalog.error && errorMessage(catalog.error)}
      </PageMessage>
    )
  }

  const initial = { type: existing?.type ?? '', name: existing?.name ?? '', description: existing?.description ?? '' }

  async function submit(values, { setErrors }) {
    const cast = schema.cast(values)
    const result = await save({
      id: existing?.id,
      type: cast.type,
      name: cast.name,
      description: cast.description || null,
      details: existing?.details ?? {},
      displayOrder: existing?.displayOrder ?? 0,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    } else if (!existing && cast.type === 'TRAVEL_PROTECTION') {
      // An insurance is only worth selling once it says what it covers.
      navigate(`/airline/extras/${result.data.id}`)
    } else {
      navigate('/airline/extras')
    }
  }

  return (
    <>
      <h1 className="text-3xl sm:text-4xl">{existing ? `Edit ${existing.name}` : 'Add extra'}</h1>
      <Formik initialValues={initial} validationSchema={schema} onSubmit={submit} enableReinitialize>
        {({ isSubmitting }) => (
          <Form noValidate className="mt-8 flex max-w-3xl flex-col gap-6">
            {error && <Notice tone="error">{errorMessage(error)}</Notice>}
            <div className="grid gap-5 sm:grid-cols-2">
              <SelectField name="type" label="Kind of extra">
                <option value="">Choose a kind</option>
                {Object.entries(EXTRA_TYPE).map(([value, label]) => (
                  <option key={value} value={value}>
                    {label}
                  </option>
                ))}
              </SelectField>
              <FormField name="name" label="Name" />
              <FormField name="description" label="Description" optional className="sm:col-span-2" />
            </div>
            <div className="flex flex-wrap gap-3">
              <Button type="submit" busy={isSubmitting}>
                {existing ? 'Save changes' : 'Add extra'}
              </Button>
              <Button asChild variant="secondary">
                <Link to="/airline/extras">{existing ? 'Back to extras' : 'Cancel'}</Link>
              </Button>
            </div>
          </Form>
        )}
      </Formik>
      {existing?.type === 'TRAVEL_PROTECTION' && <Coverages insurance={existing} />}
    </>
  )
}

const coverageSchema = object({
  coverageType: string().required('Choose what is covered'),
  name: string().trim().required('Enter the name').max(100, 'At most 100 characters'),
  coverageAmount: amount().required('Enter the amount').moreThan(0, 'Above 0'),
  claimCondition: string().trim().max(500, 'At most 500 characters'),
})

/** What the insurance pays for. Each kind of cover can be on it once. */
function Coverages({ insurance }) {
  const { data: coverages, error, refetch } = useCoveragesQuery(insurance.id)
  const [save, saving] = useSaveCoverageMutation()
  const left = Object.entries(COVERAGE_TYPE).filter(([type]) => !coverages?.some((one) => one.coverageType === type))

  async function submit(values, { setErrors, resetForm }) {
    const cast = coverageSchema.cast(values)
    const result = await save({
      ancillaryId: insurance.id,
      coverageType: cast.coverageType,
      name: cast.name,
      coverageAmount: cast.coverageAmount,
      claimCondition: cast.claimCondition || null,
      displayOrder: coverages?.length ?? 0,
      active: true,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    } else {
      resetForm()
    }
  }

  return (
    <section className="mt-12 max-w-3xl" aria-labelledby="covers-title">
      <h2 id="covers-title" className="text-xl">
        What it covers
      </h2>
      {error && (
        <Notice tone="error" className="mt-3">
          <p>{errorMessage(error)}</p>
          <Button variant="secondary" className="mt-3" onClick={refetch}>
            Try again
          </Button>
        </Notice>
      )}
      {coverages?.length === 0 && (
        <p className="text-muted mt-2">Nothing yet, so travelers cannot see what {insurance.name} pays for.</p>
      )}
      {coverages?.length > 0 && (
        <ul className="border-line mt-3 border-t">
          {coverages.map((coverage) => (
            <CoverageRow key={coverage.id} coverage={coverage} />
          ))}
        </ul>
      )}
      {coverages && left.length > 0 && (
        <Formik
          initialValues={{ coverageType: '', name: '', coverageAmount: '', claimCondition: '' }}
          validationSchema={coverageSchema}
          onSubmit={submit}
        >
          {({ isSubmitting }) => (
            <Form noValidate className="mt-6">
              <fieldset className="grid items-start gap-x-5 gap-y-4 sm:grid-cols-2">
                <legend className="mb-3 font-extrabold">Add a cover</legend>
                <SelectField name="coverageType" label="Covered">
                  <option value="">Choose what is covered</option>
                  {left.map(([value, label]) => (
                    <option key={value} value={value}>
                      {label}
                    </option>
                  ))}
                </SelectField>
                <FormField name="name" label="Name of the cover" hint="What travelers read, e.g. Lost bags" />
                <FormField name="coverageAmount" label="Pays up to ₹" inputMode="decimal" />
                <FormField name="claimCondition" label="Condition" optional hint="E.g. Delay of more than 3 hours" />
              </fieldset>
              {saving.error && (
                <Notice tone="error" className="mt-4">
                  {errorMessage(saving.error)}
                </Notice>
              )}
              <Button type="submit" variant="secondary" className="mt-4" busy={isSubmitting}>
                Add cover
              </Button>
            </Form>
          )}
        </Formik>
      )}
    </section>
  )
}

function CoverageRow({ coverage }) {
  const [remove, { error, isLoading }] = useDeleteCoverageMutation()
  return (
    <li className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-3">
      <span>
        <span className="font-bold">{coverage.name}</span>
        <span className="text-muted block text-[0.9375rem]">
          {COVERAGE_TYPE[coverage.coverageType]}, up to {money(coverage.coverageAmount)}
          {coverage.claimCondition && `. ${coverage.claimCondition}`}
        </span>
      </span>
      <Button
        variant="quiet"
        className="h-10 px-4"
        busy={isLoading}
        aria-label={`Remove ${coverage.name}`}
        onClick={() => remove(coverage.id)}
      >
        Remove
      </Button>
      {error && (
        <Notice tone="error" className="col-span-full mt-1">
          {errorMessage(error)}
        </Notice>
      )}
    </li>
  )
}
