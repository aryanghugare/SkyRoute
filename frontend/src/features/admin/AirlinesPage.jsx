import { useSearchParams } from 'react-router'

import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Confirm } from '@/components/ui/Confirm'
import { controlStyle } from '@/components/ui/Field'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { Pages } from '@/components/ui/Pages'
import { Select } from '@/components/ui/SelectField'
import { cn } from '@/lib/cn'
import { errorMessage } from '@/lib/errors'
import { moment } from '@/lib/format'

import { useAirlinesQuery, useApproveAirlineMutation, useBanAirlineMutation, useSuspendAirlineMutation } from './adminApi'
import { AIRLINE_STATUS } from './labels'

/** Every airline that applied. An airline sells flights only after an admin approved it. */
export function AirlinesPage() {
  const [params, setParams] = useSearchParams()
  const status = params.get('status') ?? ''
  const keyword = params.get('q') ?? ''
  const page = Math.max(1, Number(params.get('page')) || 1)
  const { data, error, isLoading, isFetching, refetch } = useAirlinesQuery({
    status: status || undefined,
    keyword: keyword || undefined,
    page: page - 1,
  })
  const open = (next) => {
    const merged = { status, q: keyword, page: String(page), ...next }
    setParams(Object.fromEntries(Object.entries(merged).filter(([key, value]) => value && !(key === 'page' && value === '1'))))
  }

  function search(event) {
    event.preventDefault()
    open({ q: new FormData(event.currentTarget).get('q').trim(), page: '1' })
  }

  return (
    <>
      <h1 className="text-3xl sm:text-4xl">Airlines</h1>
      <div className="mt-6 grid items-end gap-4 sm:grid-cols-[14rem_minmax(0,24rem)]">
        <label className="flex flex-col gap-1.5 font-bold">
          Status
          <Select value={status} className="font-normal" onChange={({ target }) => open({ status: target.value, page: '1' })}>
            <option value="">All airlines</option>
            {Object.entries(AIRLINE_STATUS).map(([value, { label }]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </Select>
        </label>
        <form role="search" className="flex items-end gap-2" onSubmit={search}>
          <label className="flex min-w-0 flex-1 flex-col gap-1.5 font-bold">
            Name or code
            <input key={keyword} name="q" defaultValue={keyword} className={`${controlStyle} font-normal`} />
          </label>
          <Button type="submit" variant="secondary" className="h-12">
            Search
          </Button>
        </form>
      </div>
      <div className="mt-8" aria-busy={isFetching}>
        {error && (
          <Notice tone="error">
            <p>{errorMessage(error)}</p>
            <Button variant="secondary" className="mt-3" onClick={refetch}>
              Try again
            </Button>
          </Notice>
        )}
        {isLoading && <div className="bg-panel h-64 animate-pulse rounded-lg" />}
        {data?.content.length === 0 && (
          <PageMessage title="No airlines here" className="py-4">
            {status || keyword ? 'Nothing matches. Try another status or name.' : 'No airline has registered yet.'}
          </PageMessage>
        )}
        {data?.content.length > 0 && (
          <ul className="border-line border-t">
            {data.content.map((airline) => (
              <Row key={airline.id} airline={airline} />
            ))}
          </ul>
        )}
        {!error && data?.totalPages > 1 && (
          <Pages page={page} last={data.totalPages} onChange={(next) => open({ page: String(next) })} />
        )}
      </div>
    </>
  )
}

function Row({ airline }) {
  const { name, status } = airline
  const [approve, approval] = useApproveAirlineMutation()
  const [suspend, suspension] = useSuspendAirlineMutation()
  const [ban, banning] = useBanAirlineMutation()
  return (
    <li className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-4 lg:grid-cols-[6.5rem_minmax(0,1fr)_7.5rem_auto]">
      <span className="font-data font-bold">
        {airline.iataCode} <span className="text-muted font-normal">{airline.icaoCode}</span>
      </span>
      <span className="max-lg:order-2 max-lg:col-span-2">
        <span className="font-bold">{name}</span>
        <span className="text-muted block text-[0.9375rem] break-words">
          {[airline.country, airline.alliance, airline.supportEmail].filter(Boolean).join(', ')}
        </span>
        <span className="text-muted block text-[0.9375rem]">Registered {moment(airline.createdAt)}</span>
      </span>
      <span className="max-lg:order-1">
        <Badge tone={AIRLINE_STATUS[status].tone}>{AIRLINE_STATUS[status].label}</Badge>
      </span>
      <span
        className={cn(
          'flex flex-wrap gap-2 max-lg:order-3 max-lg:col-span-2 max-lg:mt-1 lg:w-56 lg:justify-end',
          // Nothing can be done with a banned airline, so on a phone the empty line goes.
          status === 'BANNED' && 'max-lg:hidden',
        )}
      >
        {status !== 'ACTIVE' && status !== 'BANNED' && (
          <Confirm
            title={status === 'PENDING' ? `Approve ${name}?` : `Lift the suspension of ${name}?`}
            text={
              status === 'PENDING'
                ? 'The airline can then add aircraft and flights, and travelers can book them.'
                : 'Its flights show up in the search again.'
            }
            confirmLabel={status === 'PENDING' ? 'Approve' : 'Lift suspension'}
            busy={approval.isLoading}
            error={approval.error}
            onConfirm={() => approve(airline.id)}
          >
            <Button variant="secondary" className="h-10 px-4" aria-label={`${status === 'PENDING' ? 'Approve' : 'Reinstate'} ${name}`}>
              {status === 'PENDING' ? 'Approve' : 'Reinstate'}
            </Button>
          </Confirm>
        )}
        {status === 'ACTIVE' && (
          <Confirm
            title={`Suspend ${name}?`}
            text="Its flights are hidden from travelers until you lift the suspension. Bookings that were made stay valid."
            confirmLabel="Suspend"
            busy={suspension.isLoading}
            error={suspension.error}
            onConfirm={() => suspend(airline.id)}
          >
            <Button variant="secondary" className="h-10 px-4" aria-label={`Suspend ${name}`}>
              Suspend
            </Button>
          </Confirm>
        )}
        {status !== 'BANNED' && (
          <Confirm
            title={status === 'PENDING' ? `Reject ${name}?` : `Ban ${name}?`}
            text="The airline can never sell flights on SkyRoute again. This cannot be undone."
            confirmLabel={status === 'PENDING' ? 'Reject for good' : 'Ban for good'}
            cancelLabel="Keep it"
            busy={banning.isLoading}
            error={banning.error}
            onConfirm={() => ban(airline.id)}
          >
            <Button variant="quiet" className="h-10 px-4" aria-label={`${status === 'PENDING' ? 'Reject' : 'Ban'} ${name}`}>
              {status === 'PENDING' ? 'Reject' : 'Ban'}
            </Button>
          </Confirm>
        )}
      </span>
    </li>
  )
}
