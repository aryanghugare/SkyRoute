import { Form, Formik } from 'formik'
import { useSelector } from 'react-redux'
import { object, string } from 'yup'

import { selectUser } from '@/app/session'
import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { errorMessage, fieldErrors } from '@/lib/errors'
import { useTitle } from '@/lib/useTitle'
import { phone } from '@/lib/validation'

import { useUpdateProfileMutation } from './authApi'

const schema = object({
  fullName: string().trim().required('Enter your full name').max(100, 'At most 100 characters'),
  phone: phone(),
})

export function ProfilePage() {
  useTitle('Profile')
  const user = useSelector(selectUser)
  const [update, { error, isSuccess, reset }] = useUpdateProfileMutation()

  async function submit(values, { setErrors }) {
    const { fullName, phone: number } = schema.cast(values)
    const result = await update({ fullName, phone: number || null })
    if (result.error) {
      setErrors(fieldErrors(result.error))
    }
  }

  return (
    <div className="wrap max-w-xl py-10 sm:py-14">
      <h1 className="text-3xl sm:text-4xl">Profile</h1>
      <p className="text-muted mt-3">
        You log in with <span className="text-ink font-bold break-words">{user.email}</span>. New bookings start with
        these details as the contact.
      </p>
      <Formik
        // Saved values come back from the server and fill the form again.
        enableReinitialize
        initialValues={{ fullName: user.fullName, phone: user.phone ?? '' }}
        validationSchema={schema}
        onSubmit={submit}
      >
        {({ dirty, isSubmitting }) => (
          <Form noValidate className="mt-8 flex flex-col gap-5" onChange={() => (isSuccess || error) && reset()}>
            {error && <Notice tone="error">{errorMessage(error)}</Notice>}
            {isSuccess && <Notice tone="success">Your changes are saved.</Notice>}
            <FormField name="fullName" label="Full name" autoComplete="name" />
            <FormField
              name="phone"
              label="Mobile number"
              optional
              type="tel"
              autoComplete="tel"
              hint="With country code, e.g. +91 98765 43210"
            />
            <Button type="submit" size="lg" className="self-start max-sm:w-full" disabled={!dirty} busy={isSubmitting}>
              Save changes
            </Button>
          </Form>
        )}
      </Formik>
    </div>
  )
}
