import { Field, Form, Formik } from 'formik'
import { Building2, TicketsPlane } from 'lucide-react'
import { Link, useLocation, useSearchParams } from 'react-router'
import { object, string } from 'yup'

import { ROLES } from '@/app/session'
import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { errorMessage, fieldErrors } from '@/lib/errors'
import { useTitle } from '@/lib/useTitle'

import { useSignupMutation } from './authApi'
import { AuthLayout } from './AuthLayout'
import { PasswordField } from './PasswordField'

const schema = object({
  role: string().required(),
  fullName: string().trim().required('Enter your full name').max(100, 'At most 100 characters'),
  email: string().trim().required('Enter your email').email('Enter a valid email, e.g. asha@example.com'),
  // People type spaces and dashes; the server wants +919876543210.
  phone: string()
    .transform((value) => value?.replace(/[\s()-]/g, ''))
    .matches(/^(\+[1-9][0-9]{7,14})?$/, 'Start with the country code, e.g. +91 98765 43210'),
  password: string().required('Choose a password').min(8, 'Use at least 8 characters'),
})

const ACCOUNTS = [
  { role: ROLES.traveler, icon: TicketsPlane, title: 'I book flights', text: 'Search, pay and get tickets' },
  { role: ROLES.airline, icon: Building2, title: 'I run an airline', text: 'Sell seats on SkyRoute' },
]

export function SignupPage() {
  useTitle('Create an account')
  const [signup, { error }] = useSignupMutation()
  const [params] = useSearchParams()
  const { state } = useLocation()

  async function submit(values, { setErrors }) {
    const { phone, ...rest } = schema.cast(values)
    const result = await signup(phone ? { ...rest, phone } : rest)
    if (result.error) {
      setErrors(fieldErrors(result.error))
    }
  }

  return (
    <AuthLayout title="Create an account" intro="It takes a minute. You need it to book and to see your tickets.">
      <Formik
        initialValues={{
          role: params.get('for') === 'airline' ? ROLES.airline : ROLES.traveler,
          fullName: '',
          email: '',
          phone: '',
          password: '',
        }}
        validationSchema={schema}
        onSubmit={submit}
      >
        {({ isSubmitting }) => (
          <Form noValidate className="flex flex-col gap-5">
            {error && <Notice tone="error">{errorMessage(error)}</Notice>}
            <fieldset>
              <legend className="mb-1.5 font-bold">What brings you here?</legend>
              <div className="grid gap-3 sm:grid-cols-2">
                {ACCOUNTS.map(({ role, icon: Icon, title, text }) => (
                  <label
                    key={role}
                    className="border-control has-checked:border-sky has-checked:bg-sky-soft has-focus-visible:outline-sky flex cursor-pointer gap-3 rounded-md border-2 p-3 has-focus-visible:outline-3 has-focus-visible:outline-offset-2"
                  >
                    <Field type="radio" name="role" value={role} className="sr-only" />
                    <Icon className="text-sky mt-0.5 size-6 shrink-0" aria-hidden />
                    <span>
                      <span className="block leading-snug font-bold">{title}</span>
                      <span className="text-muted block text-[0.9375rem] leading-snug">{text}</span>
                    </span>
                  </label>
                ))}
              </div>
            </fieldset>
            <FormField name="fullName" label="Full name" autoComplete="name" />
            <FormField name="email" label="Email" type="email" autoComplete="email" />
            <FormField
              name="phone"
              label="Mobile number"
              optional
              type="tel"
              autoComplete="tel"
              hint="With country code, e.g. +91 98765 43210"
            />
            <PasswordField hint="At least 8 characters" autoComplete="new-password" />
            <Button type="submit" size="lg" busy={isSubmitting}>
              Create account
            </Button>
            <p>
              Already have an account?{' '}
              <Link to="/login" state={state} className="text-sky font-bold underline underline-offset-4">
                Log in
              </Link>
            </p>
          </Form>
        )}
      </Formik>
    </AuthLayout>
  )
}
