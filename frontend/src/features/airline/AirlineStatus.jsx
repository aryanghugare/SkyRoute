import { AlertDialog } from 'radix-ui'

import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { errorMessage } from '@/lib/errors'

import { useWithdrawAirlineMutation } from './airlineApi'

const STATUS = {
  PENDING: ['info', 'Waiting for approval', 'A SkyRoute admin is looking at your airline. This page updates by itself.'],
  ACTIVE: ['success', 'Approved', 'Your airline can sell flights on SkyRoute.'],
  SUSPENDED: ['error', 'Suspended', 'Your flights are hidden from travelers until an admin lifts the suspension.'],
  BANNED: ['error', 'Banned', 'Your airline can no longer sell flights on SkyRoute.'],
}

export function AirlineStatus({ airline }) {
  const [tone, title, text] = STATUS[airline.status]
  const facts = [
    ['IATA code', airline.iataCode],
    ['ICAO code', airline.icaoCode],
    ['Country', airline.country],
    ['Alliance', airline.alliance],
    ['Website', airline.website],
    ['Support email', airline.supportEmail],
    ['Support phone', airline.supportPhone],
  ].filter(([, value]) => value)
  return (
    <>
      <h1 className="text-3xl sm:text-4xl">{airline.name}</h1>
      <Notice tone={tone} className="mt-6">
        <p className="font-bold">{title}</p>
        <p>{text}</p>
      </Notice>
      <dl className="border-line mt-8 border-t">
        {facts.map(([label, value]) => (
          <div key={label} className="border-line grid gap-x-6 border-b py-3 sm:grid-cols-[12rem_minmax(0,1fr)]">
            <dt className="text-muted">{label}</dt>
            <dd className="font-bold break-words">{value}</dd>
          </div>
        ))}
      </dl>
      {airline.status === 'PENDING' && <Withdraw name={airline.name} />}
    </>
  )
}

function Withdraw({ name }) {
  const [withdraw, { error, isLoading }] = useWithdrawAirlineMutation()
  return (
    <AlertDialog.Root>
      <AlertDialog.Trigger asChild>
        <Button variant="secondary" className="mt-8">
          Withdraw application
        </Button>
      </AlertDialog.Trigger>
      <AlertDialog.Portal>
        <AlertDialog.Overlay className="bg-ink/60 fixed inset-0 z-50" />
        <AlertDialog.Content className="bg-page fixed top-1/2 left-1/2 z-50 w-[calc(100%-2rem)] max-w-md -translate-1/2 rounded-lg p-6 shadow-xl">
          <AlertDialog.Title className="text-2xl">Withdraw {name}?</AlertDialog.Title>
          <AlertDialog.Description className="text-muted mt-3">
            The application is deleted. You can register the airline again at any time.
          </AlertDialog.Description>
          {error && (
            <Notice tone="error" className="mt-4">
              {errorMessage(error)}
            </Notice>
          )}
          <div className="mt-6 flex flex-wrap justify-end gap-3">
            <AlertDialog.Cancel asChild>
              <Button variant="secondary">Keep it</Button>
            </AlertDialog.Cancel>
            <Button busy={isLoading} onClick={() => withdraw()}>
              Withdraw
            </Button>
          </div>
        </AlertDialog.Content>
      </AlertDialog.Portal>
    </AlertDialog.Root>
  )
}
