import { api } from '@/app/api'

export const { useAirportsQuery, useSearchFlightsQuery } = api.injectEndpoints({
  endpoints: (build) => ({
    airports: build.query({
      query: () => '/api/airports',
      transformResponse: (airports) => [...airports].sort((a, b) => a.city.name.localeCompare(b.city.name)),
      keepUnusedDataFor: 3600,
      providesTags: ['Airport'],
    }),
    /** Seats and prices change all the time, so an old answer is never shown again. */
    searchFlights: build.query({
      query: (params) => ({ url: '/api/flights/search', params }),
      keepUnusedDataFor: 0,
    }),
  }),
})
