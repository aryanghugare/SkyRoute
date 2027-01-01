import { Link, useSearchParams } from 'react-router'

import { Button } from '@/components/ui/Button'
import { Confirm } from '@/components/ui/Confirm'
import { controlStyle } from '@/components/ui/Field'
import { Notice } from '@/components/ui/Notice'
import { PageMessage } from '@/components/ui/PageMessage'
import { Pages } from '@/components/ui/Pages'
import { errorMessage } from '@/lib/errors'

import { useCitiesQuery, useDeleteCityMutation } from './adminApi'

/** The cities SkyRoute knows. An airport belongs to one of them. */
export function CitiesPage() {
  const [params, setParams] = useSearchParams()
  const keyword = params.get('q') ?? ''
  const page = Math.max(1, Number(params.get('page')) || 1)
  const { data, error, isLoading, isFetching, refetch } = useCitiesQuery({ keyword: keyword || undefined, page: page - 1 })
  const open = (next) => {
    const merged = { q: keyword, page: String(page), ...next }
    setParams(Object.fromEntries(Object.entries(merged).filter(([key, value]) => value && !(key === 'page' && value === '1'))))
  }

  function search(event) {
    event.preventDefault()
    open({ q: new FormData(event.currentTarget).get('q').trim(), page: '1' })
  }

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-3xl sm:text-4xl">Cities</h1>
        <Button asChild>
          <Link to="/admin/cities/new">Add city</Link>
        </Button>
      </div>
      <form role="search" className="mt-6 flex max-w-md items-end gap-2" onSubmit={search}>
        <label className="flex min-w-0 flex-1 flex-col gap-1.5 font-bold">
          Name or code
          <input key={keyword} name="q" defaultValue={keyword} className={`${controlStyle} font-normal`} />
        </label>
        <Button type="submit" variant="secondary" className="h-12">
          Search
        </Button>
      </form>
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
          <PageMessage title={keyword ? 'No city matches' : 'No cities yet'} className="py-4">
            {keyword ? 'Try another name or code.' : 'Add the first city, then its airports.'}
          </PageMessage>
        )}
        {data?.content.length > 0 && (
          <ul className="border-line border-t">
            {data.content.map((city) => (
              <Row key={city.id} city={city} />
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

function Row({ city }) {
  const [remove, { error, isLoading }] = useDeleteCityMutation()
  return (
    <li className="border-line grid grid-cols-[4.5rem_minmax(0,1fr)_auto] items-center gap-x-4 gap-y-1 border-b py-3 sm:gap-x-6">
      <span className="font-data font-bold">{city.cityCode}</span>
      <span className="leading-snug">
        <span className="font-bold">{city.name}</span>
        <span className="text-muted block text-[0.9375rem]">
          {city.countryName} ({city.countryCode}){city.regionCode && `, region ${city.regionCode}`}
        </span>
      </span>
      <span className="flex gap-2 max-sm:col-span-3">
        <Button asChild variant="secondary" className="h-10 px-4">
          <Link to={`/admin/cities/${city.id}`} aria-label={`Edit ${city.name}`}>
            Edit
          </Link>
        </Button>
        <Confirm
          title={`Delete ${city.name}?`}
          text="A city that still has airports cannot be deleted. Delete its airports first."
          confirmLabel="Delete"
          cancelLabel="Keep it"
          busy={isLoading}
          error={error}
          onConfirm={() => remove(city.id)}
        >
          <Button variant="quiet" className="h-10 px-4" aria-label={`Delete ${city.name}`}>
            Delete
          </Button>
        </Confirm>
      </span>
    </li>
  )
}
