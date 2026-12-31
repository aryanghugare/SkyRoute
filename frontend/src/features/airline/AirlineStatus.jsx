import { Button } from '@/components/ui/Button'
import { Confirm } from '@/components/ui/Confirm'
import { Notice } from '@/components/ui/Notice'

import { useWithdrawAirlineMutation } from './airlineApi'

const STATUS = {
  PENDING: ['info', 'Waiting for approval', 'A SkyRoute admin is looking at your airline. This page updates by itself.'],
  ACTIVE: ['success', 'Approved', 'Your airline can sell flights on SkyRoute.'],
  SUSPENDED: ['error', 'Suspended', 'Your flights are hidden from travelers until an admin lifts the suspension.'],
  BANNED: ['error', 'Banned', 'Your airline can no longer sell flights on SkyRoute.'],
}

export function AirlineStatus({ airline }) {
  const [tone, title, text] = STATUS[airline.status]
  return (
    <>
      <h1 className="text-3xl sm:text-4xl">{airline.name}</h1>
      <Notice tone={tone} className="mt-6">
        <p className="font-bold">{title}</p>
        <p>{text}</p>
      </Notice>
      <dl className="border-line mt-8 border-t">
        {factsOf(airline).map(([label, value]) => (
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

/** What the airline told SkyRoute about itself, without the parts it left empty. */
export const factsOf = (airline) =>
  [
    ['IATA code', airline.iataCode],
    ['ICAO code', airline.icaoCode],
    ['Country', airline.country],
    ['Alliance', airline.alliance],
    ['Website', airline.website],
    ['Support email', airline.supportEmail],
    ['Support phone', airline.supportPhone],
  ].filter(([, value]) => value)

function Withdraw({ name }) {
  const [withdraw, { error, isLoading }] = useWithdrawAirlineMutation()
  return (
    <Confirm
      title={`Withdraw ${name}?`}
      text="The application is deleted. You can register the airline again at any time."
      confirmLabel="Withdraw"
      cancelLabel="Keep it"
      busy={isLoading}
      error={error}
      onConfirm={() => withdraw()}
    >
      <Button variant="secondary" className="mt-8">
        Withdraw application
      </Button>
    </Confirm>
  )
}
