import { cn } from '@/lib/cn'

/** The links of the header, by who is looking. A page is added here once it exists. */
export function linksFor() {
  return []
}

/** Where a person starts after logging in. */
export const homeOf = () => '/'

export const navLinkStyle = ({ isActive } = {}) =>
  cn('hover:bg-sky-soft flex h-11 items-center rounded-md px-4 font-bold', isActive && 'text-sky')
