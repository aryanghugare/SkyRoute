import { Menu, X } from 'lucide-react'
import { useState } from 'react'
import { useSelector } from 'react-redux'
import { NavLink } from 'react-router'

import { selectUser } from '@/app/session'

import { AccountLinks } from './AccountLinks'
import { Logo } from './Logo'
import { linksFor, navLinkStyle } from './navigation'

export function Header() {
  const user = useSelector(selectUser)
  const [open, setOpen] = useState(false)
  const close = () => setOpen(false)
  const links = linksFor(user).map(({ to, label }) => (
    <NavLink key={to} to={to} end className={navLinkStyle} onClick={close}>
      {label}
    </NavLink>
  ))
  return (
    <header
      className="bg-page border-line sticky top-0 z-40 border-b"
      onKeyDown={(event) => event.key === 'Escape' && close()}
    >
      <div className="wrap flex h-16 items-center justify-between gap-6">
        <Logo />
        <nav aria-label="Main" className="hidden items-center gap-1 md:flex">
          {links}
          <AccountLinks user={user} />
        </nav>
        <button
          type="button"
          className="hover:bg-sky-soft -mr-2 flex size-11 items-center justify-center rounded-md md:hidden"
          aria-label={open ? 'Close menu' : 'Open menu'}
          aria-expanded={open}
          aria-controls="phone-menu"
          onClick={() => setOpen(!open)}
        >
          {open ? <X aria-hidden /> : <Menu aria-hidden />}
        </button>
      </div>
      {open && (
        <nav id="phone-menu" aria-label="Main" className="wrap border-line flex flex-col gap-1 border-t py-3 md:hidden">
          {links}
          <AccountLinks user={user} onChoose={close} />
        </nav>
      )}
    </header>
  )
}
