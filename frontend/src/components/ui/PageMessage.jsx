import { cn } from '@/lib/cn'

/** Fills the place of content that is missing: nothing found, not loaded, not built yet. */
export function PageMessage({ title, children, action, className }) {
  return (
    <div className={cn('flex flex-col items-start gap-3 py-12', className)}>
      <h2 className="text-2xl">{title}</h2>
      <div className="text-muted max-w-prose">{children}</div>
      {action && <div className="pt-2">{action}</div>}
    </div>
  )
}
