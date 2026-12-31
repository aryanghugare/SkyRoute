import { cn } from '@/lib/cn'

/**
 * One bar per item: its height is the total, the filled part is the value. Few bars with room
 * between them, so it stays readable on a phone. Screen readers get the sentence of each bar.
 */
export function BarChart({ items, describe, className }) {
  const highest = Math.max(1, ...items.map((item) => item.total))
  return (
    <ul className={cn('flex h-52 items-stretch gap-2 sm:gap-4', className)}>
      {items.map((item) => (
        <li key={item.label} className="flex min-w-0 flex-1 flex-col items-center">
          <span className="sr-only">{describe(item)}</span>
          <span className="font-data text-[0.8125rem] leading-5 font-bold" aria-hidden>
            {item.value}
          </span>
          <span className="flex w-full max-w-12 flex-1 flex-col justify-end" aria-hidden>
            <span
              className="bg-sky-soft flex w-full flex-col justify-end rounded-t-sm"
              style={{ height: `${Math.max(2, (item.total / highest) * 100)}%` }}
            >
              <span
                className="bg-sky w-full rounded-t-sm"
                style={{ height: `${item.total ? (item.value / item.total) * 100 : 0}%` }}
              />
            </span>
          </span>
          <span className="text-muted border-line mt-0 w-full truncate border-t pt-1.5 text-center text-[0.8125rem]" aria-hidden>
            {item.label}
          </span>
        </li>
      ))}
    </ul>
  )
}
