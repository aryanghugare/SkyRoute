import { Link, NavLink, useNavigate } from 'react-router'

import { Button } from '@/components/ui/Button'
import { useLogoutMutation } from '@/features/auth/authApi'

import { navLinkStyle } from './navigation'

/** Log in and sign up, or who is logged in. */
export function AccountLinks({ user, onChoose }) {
  const [logout, { isLoading }] = useLogoutMutation()
  const navigate = useNavigate()
  if (!user) {
    return (
      <>
        <NavLink to="/login" className={navLinkStyle} onClick={onChoose}>
          Log in
        </NavLink>
        <Button asChild variant="secondary" className="max-md:mt-1 md:ml-2">
          <Link to="/signup" onClick={onChoose}>
            Create an account
          </Link>
        </Button>
      </>
    )
  }
  return (
    <>
      <span className="text-muted max-w-56 truncate px-4 max-md:order-first max-md:py-2" title={user.email}>
        {user.fullName}
      </span>
      <Button
        variant="quiet"
        className="max-md:justify-start max-md:px-4"
        busy={isLoading}
        onClick={async () => {
          await navigate('/')
          await logout()
          onChoose?.()
        }}
      >
        Log out
      </Button>
    </>
  )
}
