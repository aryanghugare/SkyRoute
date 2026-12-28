import { useSelector } from 'react-redux'
import { Navigate, Outlet, useLocation } from 'react-router'

import { selectUser } from '@/app/session'
import { PageMessage } from '@/components/ui/PageMessage'

/** Only for the look of things: the server checks every request again. */
export function RequireRole({ role }) {
  const user = useSelector(selectUser)
  const location = useLocation()
  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />
  }
  if (role && user.role !== role) {
    return (
      <div className="wrap">
        <PageMessage title="This page is not for your account">
          You are logged in as {user.email}. Log out and use another account to open it.
        </PageMessage>
      </div>
    )
  }
  return <Outlet />
}
