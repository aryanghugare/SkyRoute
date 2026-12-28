import { Form, Formik } from 'formik'
import { Link, useLocation } from 'react-router'
import { object, string } from 'yup'

import { Button } from '@/components/ui/Button'
import { FormField } from '@/components/ui/FormField'
import { Notice } from '@/components/ui/Notice'
import { errorMessage } from '@/lib/errors'
import { useTitle } from '@/lib/useTitle'

import { useLoginMutation } from './authApi'
import { AuthLayout } from './AuthLayout'
import { PasswordField } from './PasswordField'

const schema = object({
  email: string().trim().required('Enter your email'),
  password: string().required('Enter your password'),
})

export function LoginPage() {
  useTitle('Log in')
  const [login, { error }] = useLoginMutation()
  const { state } = useLocation()
  return (
    <AuthLayout
      title="Log in"
      intro={state?.from ? 'Please log in to go on.' : 'Your bookings and tickets are waiting for you.'}
    >
      <Formik
        initialValues={{ email: '', password: '' }}
        validationSchema={schema}
        onSubmit={(values) => login(schema.cast(values))}
      >
        {({ isSubmitting }) => (
          <Form noValidate className="flex flex-col gap-5">
            {error && <Notice tone="error">{errorMessage(error)}</Notice>}
            <FormField name="email" label="Email" type="email" autoComplete="email" />
            <PasswordField autoComplete="current-password" />
            <Button type="submit" size="lg" busy={isSubmitting}>
              Log in
            </Button>
            <p>
              New to SkyRoute?{' '}
              <Link to="/signup" state={state} className="text-sky font-bold underline underline-offset-4">
                Create an account
              </Link>
            </p>
          </Form>
        )}
      </Formik>
    </AuthLayout>
  )
}
