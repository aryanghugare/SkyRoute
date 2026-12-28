import { Link } from 'react-router'

export function Logo() {
  return (
    <Link to="/" className="flex h-11 items-center gap-2.5 text-[1.375rem] font-extrabold tracking-tight">
      <svg viewBox="0 0 32 22" className="w-8" aria-hidden>
        <path d="M4 17C9 2 23 2 28 17" fill="none" className="stroke-sky" strokeWidth="3" strokeLinecap="round" />
        <circle cx="4" cy="18" r="3.5" className="fill-sky" />
        <circle cx="28" cy="18" r="3.5" className="fill-signal" />
      </svg>
      SkyRoute
    </Link>
  )
}
