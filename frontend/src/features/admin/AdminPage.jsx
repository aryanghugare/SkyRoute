import { Outlet } from 'react-router'

import { useTitle } from '@/lib/useTitle'

/** Where the people who run SkyRoute work. */
export function AdminPage() {
  useTitle('Admin')
  return (
    <div className="wrap py-6 sm:py-8">
      <p className="text-muted text-[0.9375rem] font-bold">SkyRoute admin</p>
      <div className="pt-4 pb-6">
        <Outlet />
      </div>
    </div>
  )
}
