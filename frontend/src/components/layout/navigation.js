import { ROLES } from '@/app/session'
import { cn } from '@/lib/cn'

/** The links of the header, by who is looking. A page is added here once it exists. */
const LINKS = {
  [ROLES.traveler]: [{ to: '/bookings', label: 'My bookings' }],
  [ROLES.airline]: [{ to: '/airline', label: 'My airline' }],
}

export const linksFor = (user) => LINKS[user?.role] ?? []

/** Where a person starts after logging in. */
export const homeOf = (user) => (user?.role === ROLES.airline ? '/airline' : '/')

export const navLinkStyle = ({ isActive } = {}) =>
  cn('hover:bg-sky-soft flex h-11 items-center rounded-md px-4 font-bold', isActive && 'text-sky')
