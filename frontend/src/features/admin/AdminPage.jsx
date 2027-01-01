import { Outlet } from 'react-router'

import { SectionTabs } from '@/components/ui/SectionTabs'
import { useTitle } from '@/lib/useTitle'

const SECTIONS = [
  { to: '/admin', label: 'Overview', end: true },
  { to: '/admin/airlines', label: 'Airlines' },
  { to: '/admin/cities', label: 'Cities' },
  { to: '/admin/airports', label: 'Airports' },
]

/** Where the people who run SkyRoute work. */
export function AdminPage() {
  useTitle('Admin')
  return (
    <div className="wrap py-6 sm:py-8">
      <p className="text-muted text-[0.9375rem] font-bold">SkyRoute admin</p>
      <SectionTabs label="Admin" sections={SECTIONS} />
      <div className="pt-8 pb-6">
        <Outlet />
      </div>
    </div>
  )
}
