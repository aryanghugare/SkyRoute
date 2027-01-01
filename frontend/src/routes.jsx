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
              { path: 'cabins', lazy: page(() => import('@/features/airline/CabinsPage'), 'CabinsPage') },
              { path: 'cabins/:id', lazy: page(() => import('@/features/airline/CabinPage'), 'CabinPage') },
              { path: 'flights', lazy: page(() => import('@/features/airline/FlightsPage'), 'FlightsPage') },
              { path: 'flights/new', lazy: page(() => import('@/features/airline/FlightForm'), 'FlightForm') },
              { path: 'flights/:id', lazy: page(() => import('@/features/airline/FlightForm'), 'FlightForm') },
              { path: 'fares', lazy: page(() => import('@/features/airline/FaresPage'), 'FaresPage') },
              { path: 'fares/new', lazy: page(() => import('@/features/airline/FarePage'), 'FarePage') },
              { path: 'fares/:id', lazy: page(() => import('@/features/airline/FarePage'), 'FarePage') },
              { path: 'schedules', lazy: page(() => import('@/features/airline/SchedulesPage'), 'SchedulesPage') },
              { path: 'schedules/new', lazy: page(() => import('@/features/airline/ScheduleForm'), 'ScheduleForm') },
              { path: 'departures', lazy: page(() => import('@/features/airline/DeparturesPage'), 'DeparturesPage') },
              {
                path: 'departures/:id',
                lazy: page(() => import('@/features/airline/DepartureForm'), 'DepartureForm'),
              },
              { path: 'meals', lazy: page(() => import('@/features/airline/MealsPage'), 'MealsPage') },
              { path: 'meals/new', lazy: page(() => import('@/features/airline/MealForm'), 'MealForm') },
              { path: 'meals/:id', lazy: page(() => import('@/features/airline/MealForm'), 'MealForm') },
              { path: 'extras', lazy: page(() => import('@/features/airline/ExtrasPage'), 'ExtrasPage') },
              { path: 'extras/new', lazy: page(() => import('@/features/airline/ExtraForm'), 'ExtraForm') },
              { path: 'extras/:id', lazy: page(() => import('@/features/airline/ExtraForm'), 'ExtraForm') },
              { path: 'sales', lazy: page(() => import('@/features/airline/SalesPage'), 'SalesPage') },
              { path: 'audit', lazy: page(() => import('@/features/airline/AuditPage'), 'AuditPage') },
            ],
          },
        ],
      },
      {
        element: <RequireRole role={ROLES.admin} />,
        children: [
          {
            path: 'admin',
            lazy: page(() => import('@/features/admin/AdminPage'), 'AdminPage'),
            children: [
              { index: true, lazy: page(() => import('@/features/admin/Overview'), 'Overview') },
              { path: 'airlines', lazy: page(() => import('@/features/admin/AirlinesPage'), 'AirlinesPage') },
              { path: 'cities', lazy: page(() => import('@/features/admin/CitiesPage'), 'CitiesPage') },
              { path: 'cities/new', lazy: page(() => import('@/features/admin/CityForm'), 'CityForm') },
              { path: 'cities/:id', lazy: page(() => import('@/features/admin/CityForm'), 'CityForm') },
              { path: 'airports', lazy: page(() => import('@/features/admin/AirportsPage'), 'AirportsPage') },
              { path: 'airports/new', lazy: page(() => import('@/features/admin/AirportForm'), 'AirportForm') },
              { path: 'airports/:id', lazy: page(() => import('@/features/admin/AirportForm'), 'AirportForm') },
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
