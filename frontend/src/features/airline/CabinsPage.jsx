import { Link, useNavigate, useSearchParams } from 'react-router'

import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { Select } from '@/components/ui/SelectField'
import { errorMessage } from '@/lib/errors'

import { useAircraftQuery } from './airlineApi'
import { useCabinsQuery, useSaveCabinMutation, useSeatMapQuery } from './cabinsApi'
import { CABIN_TYPE } from './labels'
import { Failed, Loading, Title } from './parts'

/** The cabins of one aircraft. A cabin with a seat map is what travelers choose their seats from. */
export function CabinsPage() {
  const [params, setParams] = useSearchParams()
  const fleet = useAircraftQuery()
  const inUse = (fleet.data ?? []).filter(({ status }) => status !== 'RETIRED')
  const aircraft = inUse.find(({ id }) => String(id) === params.get('aircraft')) ?? inUse[0]
  const cabins = useCabinsQuery(aircraft?.id, { skip: !aircraft })

  if (fleet.isLoading) {
    return <Loading />
  }
  if (!aircraft) {
    return (
      <PageMessage
        title={fleet.error ? 'Your aircraft could not be loaded' : 'Add an aircraft first'}
        className="py-4"
        action={
          <Button asChild>
            <Link to="/airline/aircraft/new">Add aircraft</Link>
          </Button>
        }
      >
        {fleet.error ? errorMessage(fleet.error) : 'Cabins and seats belong to an aircraft.'}
      </PageMessage>
    )
  }
  const types = Object.keys(CABIN_TYPE).filter((type) => aircraft[CABIN_TYPE[type].seats] > 0)
  return (
    <>
      <Title>Cabins and seats</Title>
      <label className="mt-6 flex max-w-xs flex-col gap-1.5 font-bold">
        Aircraft
        <Select value={aircraft.id} className="font-normal" onChange={({ target }) => setParams({ aircraft: target.value })}>
          {inUse.map((one) => (
            <option key={one.id} value={one.id}>
              {one.code}, {one.model}
            </option>
          ))}
        </Select>
      </label>
      <div className="mt-8" aria-busy={cabins.isFetching}>
        {cabins.error && <Failed error={cabins.error} onRetry={cabins.refetch} />}
        {cabins.isLoading && <Loading />}
        {cabins.data && (
          <ul className="border-line border-t">
            {types.map((type) => (
              <Row
                key={`${aircraft.id}-${type}`}
                type={type}
                aircraft={aircraft}
                cabin={cabins.data.find((cabin) => cabin.type === type)}
              />
            ))}
          </ul>
        )}
      </div>
    </>
  )
}

function Row({ type, aircraft, cabin }) {
  const navigate = useNavigate()
  const [create, { error, isLoading }] = useSaveCabinMutation()
  const map = useSeatMapQuery(cabin?.id, { skip: !cabin })
  const { label, seats } = CABIN_TYPE[type]
  const hasMap = Boolean(map.data) && !map.error

  async function setUp() {
    const result = await create({ aircraftId: aircraft.id, type })
    if (!result.error) {
      navigate(`/airline/cabins/${result.data.id}`)
    }
  }

  return (
    <li className="border-line grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-6 gap-y-1 border-b py-4 md:grid-cols-[11rem_minmax(0,1fr)_9rem_auto]">
      <span>
        <span className="block font-bold">{label}</span>
        <span className="text-muted block text-[0.9375rem]">{aircraft[seats]} seats on the aircraft</span>
      </span>
      <span className="text-muted text-[0.9375rem] max-md:order-2 max-md:col-span-2">
        {!cabin && 'Travelers cannot choose seats here yet.'}
        {cabin && map.isLoading && 'Looking for the seat map'}
        {cabin && !map.isLoading && !hasMap && 'The cabin exists, its seat map is missing.'}
        {hasMap &&
          `${map.data.name}: ${map.data.layout}, rows ${map.data.firstRow} to ${
            map.data.firstRow + map.data.totalRows - 1
          }, ${map.data.seats.length} seats`}
      </span>
      <span className="max-md:order-1 max-md:text-right">
        <Badge tone={hasMap ? 'good' : cabin ? 'todo' : 'quiet'}>
          {hasMap ? 'On sale' : cabin ? 'No seat map' : 'Not set up'}
        </Badge>
      </span>
      <span className="max-md:order-3 max-md:col-span-2 max-md:mt-1">
        {cabin ? (
          <Button asChild variant="secondary" className="h-10 px-4">
            <Link to={`/airline/cabins/${cabin.id}`} aria-label={`Open ${label}`}>
              Open
            </Link>
          </Button>
        ) : (
          <Button className="h-10 px-4" busy={isLoading} onClick={setUp} aria-label={`Set up ${label}`}>
            Set up
          </Button>
        )}
      </span>
      {error && (
        <Notice tone="error" className="order-4 col-span-full mt-2">
          {errorMessage(error)}
        </Notice>
      )}
    </li>
  )
}
