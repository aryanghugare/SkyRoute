import { useTitle } from '@/lib/useTitle'

export function HomePage() {
  useTitle()
  return (
    <div className="wrap py-16">
      <h1 className="text-4xl sm:text-5xl">Flights of many airlines, one booking</h1>
    </div>
  )
}
