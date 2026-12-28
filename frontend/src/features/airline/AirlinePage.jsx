import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { errorMessage } from '@/lib/errors'
import { useTitle } from '@/lib/useTitle'

import { useMyAirlineQuery } from './airlineApi'
import { AirlineStatus } from './AirlineStatus'
import { RegisterAirline } from './RegisterAirline'

/** Where an airline account starts: register the airline first, then see how it stands. */
export function AirlinePage() {
  useTitle('My airline')
  // Approval happens elsewhere, so look again every half minute.
  const { data: airline, error, isLoading, refetch } = useMyAirlineQuery(undefined, { pollingInterval: 30_000 })
  if (isLoading) {
    return (
      <div className="wrap max-w-3xl py-12" aria-busy>
        <div className="bg-panel h-10 w-64 animate-pulse rounded-md" />
        <div className="bg-panel mt-6 h-72 animate-pulse rounded-lg" />
      </div>
    )
  }
  return (
    <div className="wrap max-w-3xl py-10 sm:py-14">
      {error?.status === 404 && <RegisterAirline />}
      {error && error.status !== 404 && !airline && (
        <Notice tone="error">
          <p>{errorMessage(error)}</p>
          <Button variant="secondary" className="mt-3" onClick={refetch}>
            Try again
          </Button>
        </Notice>
      )}
      {airline && error?.status !== 404 && <AirlineStatus airline={airline} />}
    </div>
  )
}
