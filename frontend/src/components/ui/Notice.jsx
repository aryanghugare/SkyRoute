import { CircleAlert, CircleCheck, Info } from 'lucide-react'

import { cn } from '@/lib/cn'

const LOOKS = {
  error: ['bg-danger-soft text-danger', CircleAlert],
  success: ['bg-good-soft text-good', CircleCheck],
  info: ['bg-sky-soft text-sky-deep', Info],
}

/** A message inside a page. Errors are read out by screen readers at once. */
export function Notice({ tone = 'info', className, children }) {
  const [look, Icon] = LOOKS[tone]
  return (
    <div role={tone === 'error' ? 'alert' : 'status'} className={cn('flex gap-3 rounded-md px-4 py-3', look, className)}>
      <Icon className="mt-1 size-5 shrink-0" aria-hidden />
      <div>{children}</div>
    </div>
  )
}
