import { useId } from 'react'

import { cn } from '@/lib/cn'

export const controlStyle =
  'h-12 w-full rounded-md border border-control bg-page px-3 text-base text-ink ' +
  'placeholder:text-muted focus-visible:outline-offset-0 aria-invalid:border-danger aria-invalid:border-2'

/** Label, hint and error around one control. children gets the props that connect them. */
export function Field({ id: name, label, hint, error, optional = false, className, children }) {
  // Two forms on one page can both have a field called name, and an id has to be the only one on the page.
  const id = `${name}-${useId()}`
  const note = error || hint
  return (
    <div className={cn('flex flex-col gap-1.5', className)}>
      <label htmlFor={id} className="font-bold">
        {label}
        {optional && <span className="text-muted font-normal"> (optional)</span>}
      </label>
      {children({ id, 'aria-invalid': error ? true : undefined, 'aria-describedby': note ? `${id}-note` : undefined })}
      {note && (
        <p id={`${id}-note`} className={cn('text-[0.9375rem] leading-snug', error ? 'text-danger' : 'text-muted')}>
          {note}
        </p>
      )}
    </div>
  )
}
