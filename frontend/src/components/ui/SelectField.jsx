import { useField } from 'formik'
import { ChevronDown } from 'lucide-react'

import { cn } from '@/lib/cn'

import { controlStyle, Field } from './Field'

/** The select of the browser itself: works with every keyboard, screen reader and phone. */
export function Select({ className, children, ...props }) {
  return (
    <div className="relative">
      <select {...props} className={cn(controlStyle, 'cursor-pointer appearance-none pr-10', className)}>
        {children}
      </select>
      <ChevronDown className="text-muted pointer-events-none absolute top-3.5 right-3 size-5" aria-hidden />
    </div>
  )
}

export function SelectField({ name, label, children, className }) {
  const [field, meta] = useField(name)
  return (
    <Field id={name} label={label} error={meta.touched ? meta.error : undefined} className={className}>
      {(a11y) => (
        <Select {...field} {...a11y}>
          {children}
        </Select>
      )}
    </Field>
  )
}
