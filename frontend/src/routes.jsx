import { ROLES } from '@/app/session'
import { Layout } from '@/components/layout/Layout'
import { RequireRole } from '@/components/layout/RequireRole'
import { CrashPage } from '@/pages/CrashPage'
import { HomePage } from '@/pages/HomePage'
import { NotFoundPage } from '@/pages/NotFoundPage'

/** Loads a page only when it is opened, so the first visit stays small. */
const page = (load, name) => async () => ({ Component: (await load())[name] })

export const routes = [
  {
    element: <Layout />,
    errorElement: <CrashPage />,
    hydrateFallbackElement: <></>,
    children: [
      { index: true, element: <HomePage /> },
      { path: 'login', lazy: page(() => import('@/features/auth/LoginPage'), 'LoginPage') },
      { path: 'signup', lazy: page(() => import('@/features/auth/SignupPage'), 'SignupPage') },
      { path: 'flights', lazy: page(() => import('@/features/search/ResultsPage'), 'ResultsPage') },
      {
        element: <RequireRole role={ROLES.traveler} />,
        children: [
          { path: 'book', lazy: page(() => import('@/features/booking/BookPage'), 'BookPage') },
          { path: 'bookings', lazy: page(() => import('@/features/booking/MyBookingsPage'), 'MyBookingsPage') },
          { path: 'bookings/:id', lazy: page(() => import('@/features/booking/BookingPage'), 'BookingPage') },
        ],
      },
      {
        element: <RequireRole role={ROLES.airline} />,
        children: [
          {
            path: 'airline',
            lazy: page(() => import('@/features/airline/AirlinePage'), 'AirlinePage'),
            children: [
              { index: true, lazy: page(() => import('@/features/airline/Overview'), 'Overview') },
              { path: 'aircraft', lazy: page(() => import('@/features/airline/AircraftPage'), 'AircraftPage') },
              { path: 'aircraft/new', lazy: page(() => import('@/features/airline/AircraftForm'), 'AircraftForm') },
              { path: 'aircraft/:id', lazy: page(() => import('@/features/airline/AircraftForm'), 'AircraftForm') },
            ],
          },
        ],
      },
      {
        element: <RequireRole />,
        children: [{ path: 'profile', lazy: page(() => import('@/features/auth/ProfilePage'), 'ProfilePage') }],
      },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]
