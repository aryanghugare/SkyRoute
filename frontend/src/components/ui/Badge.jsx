import { cn } from '@/lib/cn'

const TONES = {
  good: 'bg-good-soft text-good',
  todo: 'bg-sky-soft text-sky-deep',
  quiet: 'bg-panel text-muted',
  bad: 'bg-danger-soft text-danger',
}

/** A status in one or two words. */
export function Badge({ tone = 'quiet', className, children }) {
  return (
    <span className={cn('rounded-full px-3 py-0.5 text-[0.9375rem] font-bold whitespace-nowrap', TONES[tone], className)}>
      {children}
    </span>
  )
}
