import { useEffect, useRef } from 'react'
import { NavLink, useLocation } from 'react-router'

import { cn } from '@/lib/cn'

const tabStyle = ({ isActive }) =>
  cn(
    'hover:text-sky -mb-px flex h-11 items-center border-b-2 px-3 font-bold whitespace-nowrap',
    isActive ? 'border-sky text-sky' : 'text-muted border-transparent',
  )

/** The sections of an area as tabs. Each is a page of its own: sections is a list of { to, label, end }. */
export function SectionTabs({ label, sections }) {
  const { pathname } = useLocation()
  const tabs = useRef(null)
  useEffect(() => {
    // The tabs do not all fit on a phone, so bring the open one into view.
    tabs.current?.querySelector('[aria-current="page"]')?.scrollIntoView?.({ block: 'nearest', inline: 'center' })
  }, [pathname])
  return (
    <nav ref={tabs} aria-label={label} className="border-line mt-1 flex gap-2 overflow-x-auto border-b">
      {sections.map(({ to, label: name, end }) => (
        <NavLink key={to} to={to} end={end} className={tabStyle}>
          {name}
        </NavLink>
      ))}
    </nav>
  )
}
