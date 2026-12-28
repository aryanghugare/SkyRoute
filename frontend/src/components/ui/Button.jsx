import { cva } from 'class-variance-authority'
import { LoaderCircle } from 'lucide-react'
import { Slot } from 'radix-ui'

import { cn } from '@/lib/cn'

const styles = cva(
  'inline-flex items-center justify-center gap-2 rounded-md font-bold whitespace-nowrap transition-colors disabled:opacity-60',
  {
    variants: {
      variant: {
        primary: 'bg-signal hover:bg-signal-deep text-white',
        secondary: 'bg-page text-sky hover:bg-sky-soft border-sky border-2',
        quiet: 'text-sky hover:bg-sky-soft',
      },
      size: { md: 'h-11 px-5', lg: 'h-13 px-7 text-lg' },
    },
    defaultVariants: { variant: 'primary', size: 'md' },
  },
)

/** asChild puts the look on the child instead, e.g. on a Link. */
export function Button({ variant, size, asChild, busy = false, className, children, ...props }) {
  const look = cn(styles({ variant, size }), className)
  if (asChild) {
    return (
      <Slot.Root className={look} {...props}>
        {children}
      </Slot.Root>
    )
  }
  return (
    <button type="button" className={look} {...props} disabled={busy || props.disabled} aria-busy={busy}>
      {busy && <LoaderCircle className="size-5 animate-spin" aria-hidden />}
      {children}
    </button>
  )
}
