import { Form, Formik } from 'formik'
import { Link, useNavigate, useParams } from 'react-router'
import { object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { errorMessage, fieldErrors } from '@/lib/errors'
import { whole } from '@/lib/validation'

import { Check } from './parts'
import { useMealsQuery, useSaveMealMutation } from './serviceApi'

const schema = object({
  code: string()
    .trim()
    .uppercase()
    .required('Enter the code')
    .matches(/^[A-Z0-9]{2,10}$/, '2 to 10 letters or digits, e.g. VGML'),
  name: string().trim().required('Enter the name').max(100, 'At most 100 characters'),
  mealType: string().trim().required('Enter the kind of meal').max(50, 'At most 50 characters'),
  dietaryInfo: string().trim().max(200, 'At most 200 characters'),
  ingredients: string().trim().max(2000, 'At most 2000 characters'),
  advanceBookingHours: whole().min(1, 'At least 1').max(168, 'At most 168, which is a week'),
})

/** Adds a meal to the menu, or changes the one in the address. */
export function MealForm() {
  const { id } = useParams()
  const navigate = useNavigate()
  const menu = useMealsQuery(undefined, { skip: !id })
  const [save, { error }] = useSaveMealMutation()
  const existing = id ? menu.data?.find((meal) => String(meal.id) === id) : undefined

  if (id && menu.isLoading) {
    return <div className="bg-panel h-80 animate-pulse rounded-lg" aria-busy />
  }
  if (id && !existing) {
    return (
      <PageMessage
        title={menu.error ? 'The meal could not be loaded' : 'This meal is not on your menu'}
        className="py-4"
        action={
          <Button asChild variant="secondary">
            <Link to="/airline/meals">All meals</Link>
          </Button>
        }
      >
        {menu.error && errorMessage(menu.error)}
      </PageMessage>
    )
  }

  const initial = {
    code: existing?.code ?? '',
    name: existing?.name ?? '',
    mealType: existing?.mealType ?? '',
    dietaryInfo: existing?.dietaryInfo ?? '',
    ingredients: existing?.ingredients ?? '',
    advanceBookingHours: existing?.advanceBookingHours ?? '',
    available: existing?.available ?? true,
  }

  async function submit(values, { setErrors }) {
    const cast = schema.cast(values)
    const result = await save({
      id: existing?.id,
      code: cast.code,
      name: cast.name,
      mealType: cast.mealType,
      dietaryInfo: cast.dietaryInfo || null,
      ingredients: cast.ingredients || null,
      imageUrl: existing?.imageUrl ?? null,
      advanceBookingHours: cast.advanceBookingHours ?? null,
      available: values.available,
      displayOrder: existing?.displayOrder ?? 0,
    })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    } else {
      navigate('/airline/meals')
    }
  }

  return (
    <>
      <h1 className="text-3xl sm:text-4xl">{existing ? `Edit ${existing.name}` : 'Add meal'}</h1>
      <Formik initialValues={initial} validationSchema={schema} onSubmit={submit}>
        {({ isSubmitting }) => (
          <Form noValidate className="mt-8 flex max-w-3xl flex-col gap-6">
            {error && <Notice tone="error">{errorMessage(error)}</Notice>}
            <div className="grid gap-5 sm:grid-cols-2">
              <FormField
                name="code"
                label="Code"
                hint="The short code crews know, e.g. VGML"
                maxLength={10}
                autoCapitalize="characters"
                inputClassName="font-data uppercase"
              />
              <FormField name="name" label="Name" />
              <FormField name="mealType" label="Kind of meal" hint="E.g. Vegetarian, Chicken, Dessert" />
              <FormField name="dietaryInfo" label="Dietary notes" optional hint="E.g. No nuts, gluten free" />
              <FormField name="ingredients" label="Ingredients" optional className="sm:col-span-2" />
              <FormField
                name="advanceBookingHours"
                label="Order ahead"
                optional
                hint="Hours before departure the kitchen needs"
                inputMode="numeric"
                maxLength={3}
              />
            </div>
            {existing && <Check name="available">Served at the moment</Check>}
            <div className="flex flex-wrap gap-3">
              <Button type="submit" busy={isSubmitting}>
                {existing ? 'Save changes' : 'Add meal'}
              </Button>
              <Button asChild variant="secondary">
                <Link to="/airline/meals">Cancel</Link>
              </Button>
            </div>
          </Form>
        )}
      </Formik>
    </>
  )
}
