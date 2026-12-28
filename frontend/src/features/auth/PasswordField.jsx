import { useField } from 'formik'
import { Eye, EyeOff } from 'lucide-react'
import { useState } from 'react'

import { controlStyle, Field } from '@/components/ui/Field'
import { cn } from '@/lib/cn'

export function PasswordField({ hint, autoComplete }) {
  const [field, meta] = useField('password')
  const [visible, setVisible] = useState(false)
  return (
    <Field id="password" label="Password" hint={hint} error={meta.touched ? meta.error : undefined}>
      {(a11y) => (
        <div className="relative">
          <input
            {...field}
            {...a11y}
            type={visible ? 'text' : 'password'}
            autoComplete={autoComplete}
            className={cn(controlStyle, 'pr-12')}
          />
          <button
            type="button"
            className="text-muted hover:text-ink absolute inset-y-0 right-0 flex w-12 items-center justify-center rounded-md"
            aria-label={visible ? 'Hide password' : 'Show password'}
            onClick={() => setVisible(!visible)}
          >
            {visible ? <EyeOff className="size-5" aria-hidden /> : <Eye className="size-5" aria-hidden />}
          </button>
        </div>
      )}
    </Field>
  )
}
