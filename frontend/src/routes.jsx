import { Layout } from '@/components/layout/Layout'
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
      { path: '*', element: <NotFoundPage /> },
    ],
  },
]
