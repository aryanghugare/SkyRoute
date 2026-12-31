import { Field as FormikField } from 'formik'

import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { errorMessage } from '@/lib/errors'

/** The title of a section with the one thing to do there next to it. */
export function Title({ children, action }) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-3">
      <h1 className="text-3xl sm:text-4xl">{children}</h1>
      {action}
    </div>
  )
}

/** A list that did not load, with a way to ask again. */
export function Failed({ error, onRetry }) {
  return (
    <Notice tone="error">
      <p>{errorMessage(error)}</p>
      <Button variant="secondary" className="mt-3" onClick={onRetry}>
        Try again
      </Button>
    </Notice>
  )
}

export const Loading = () => <div className="bg-panel h-64 animate-pulse rounded-lg" />

/** A checkbox of the Formik form around it. */
export function Check({ name, children }) {
  return (
    <label className="flex min-h-10 cursor-pointer items-center gap-2.5 leading-snug">
      <FormikField type="checkbox" name={name} className="accent-sky size-5 shrink-0" />
      {children}
    </label>
  )
}
