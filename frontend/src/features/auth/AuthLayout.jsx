import { useSelector } from 'react-redux'
import { Navigate, useLocation } from 'react-router'

import { selectUser } from '@/app/session'
import { homeOf } from '@/components/layout/navigation'
import { WingView } from '@/components/WingView'

/** Form on one side, sky on the other. Whoever is logged in goes on to where they wanted to be. */
export function AuthLayout({ title, intro, children }) {
  const user = useSelector(selectUser)
  const { state } = useLocation()
  if (user) {
    return <Navigate to={state?.from ?? homeOf(user)} replace />
  }
  return (
    <div className="grid lg:min-h-[calc(100dvh-4rem)] lg:grid-cols-2">
      <section className="flex justify-center px-4 py-10 sm:px-6 lg:py-16">
        <div className="w-full max-w-md">
          <h1 className="text-3xl sm:text-4xl">{title}</h1>
          <p className="text-muted mt-3 mb-8">{intro}</p>
          {children}
        </div>
      </section>
      <div className="relative hidden overflow-hidden lg:block">
        <WingView />
      </div>
    </div>
  )
}
