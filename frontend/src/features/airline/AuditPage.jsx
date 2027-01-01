import { useSearchParams } from 'react-router'

import { Badge } from '@/components/ui/Badge'
import { PageMessage } from '@/components/ui/PageMessage'
import { Pages } from '@/components/ui/Pages'
import { Select } from '@/components/ui/SelectField'
import { moment } from '@/lib/format'

import { ACTOR, AUDIT_ACTION } from './labels'
import { Failed, Loading, Title } from './parts'
import { useAuditQuery } from './serviceApi'

/** Every change to a booking of the airline: what happened, when, and who did it. Nothing here can be edited. */
export function AuditPage() {
  const [params, setParams] = useSearchParams()
  const action = params.get('action') ?? ''
  const page = Math.max(1, Number(params.get('page')) || 1)
  const { data, error, isLoading, isFetching, refetch } = useAuditQuery({ action: action || undefined, page: page - 1 })
  const open = (next) => {
    const merged = { action, page: String(page), ...next }
    setParams(Object.fromEntries(Object.entries(merged).filter(([key, value]) => value && !(key === 'page' && value === '1'))))
  }
  return (
    <>
      <Title>Audit log</Title>
      <p className="text-muted mt-2 max-w-prose">
        Every change to a booking is written down here, newest first. Entries cannot be changed or deleted.
      </p>
      <label className="mt-6 flex max-w-xs flex-col gap-1.5 font-bold">
        What happened
        <Select
          value={action}
          className="font-normal"
          onChange={({ target }) => open({ action: target.value, page: '1' })}
        >
          <option value="">Everything</option>
          {Object.entries(AUDIT_ACTION).map(([value, { label }]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </Select>
      </label>
      <div className="mt-8" aria-busy={isFetching}>
        {error && <Failed error={error} onRetry={refetch} />}
        {isLoading && <Loading />}
        {data?.content.length === 0 && (
          <PageMessage title="Nothing in the log" className="py-4">
            {action ? 'No entry of this kind yet.' : 'Entries appear with your first booking.'}
          </PageMessage>
        )}
        {data?.content.length > 0 && (
          <ul className="border-line border-t">
            {data.content.map((entry) => (
              <li
                key={entry.id}
                className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-3 lg:grid-cols-[9rem_7rem_9.5rem_minmax(0,1fr)_6rem]"
              >
                <span className="font-data text-[0.9375rem] max-lg:order-2">{moment(entry.createdAt)}</span>
                <span className="font-data font-bold max-lg:order-1">{entry.reference}</span>
                <span className="max-lg:order-1 max-lg:justify-self-end">
                  <Badge tone={AUDIT_ACTION[entry.action].tone}>{AUDIT_ACTION[entry.action].label}</Badge>
                </span>
                <span className="text-[0.9375rem] leading-snug max-lg:order-4 max-lg:col-span-2">{entry.detail}</span>
                <span className="text-muted text-[0.9375rem] max-lg:order-3 max-lg:justify-self-end lg:text-right">
                  {ACTOR[entry.actorRole] ?? 'System'}
                </span>
              </li>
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
