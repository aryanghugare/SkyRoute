import { useField } from 'formik'

import { cn } from '@/lib/cn'

import { controlStyle, Field } from './Field'

/** A text input that is connected to the Formik form around it. */
export function FormField({ name, label, hint, optional, className, inputClassName, ...input }) {
  const [field, meta] = useField(name)
  return (
    <Field
      id={name}
      label={label}
      hint={hint}
      optional={optional}
      className={className}
      error={meta.touched ? meta.error : undefined}
    >
      {(a11y) => <input {...field} {...a11y} {...input} className={cn(controlStyle, inputClassName)} />}
    </Field>
  )
}
