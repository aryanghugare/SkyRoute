import { api } from '@/app/api'

const changed = (...tags) => (_, error) => (error ? [] : tags)
const decide = (decision) => (id) => ({ url: `/api/airlines/${id}/${decision}`, method: 'POST' })
const save = (path) => ({ id, ...body }) => ({ url: id ? `${path}/${id}` : path, method: id ? 'PUT' : 'POST', body })
const remove = (path) => (id) => ({ url: `${path}/${id}`, method: 'DELETE' })

export const {
  useAirlinesQuery,
  useApproveAirlineMutation,
  useSuspendAirlineMutation,
  useBanAirlineMutation,
  useAccountCountQuery,
  useCitiesQuery,
  useAllCitiesQuery,
  useSaveCityMutation,
  useDeleteCityMutation,
  useSaveAirportMutation,
  useDeleteAirportMutation,
} = api.injectEndpoints({
  endpoints: (build) => ({
    /** Every airline that registered, whatever its status. keyword looks in the name and the codes. */
    airlines: build.query({
      query: ({ status, keyword, page = 0, size = 20 }) => ({ url: '/api/airlines', params: { status, keyword, page, size } }),
      providesTags: ['Airline'],
    }),
    /** Also lifts a suspension. */
    approveAirline: build.mutation({ query: decide('approve'), invalidatesTags: changed('Airline') }),
    suspendAirline: build.mutation({ query: decide('suspend'), invalidatesTags: changed('Airline') }),
    /** Cannot be undone. */
    banAirline: build.mutation({ query: decide('ban'), invalidatesTags: changed('Airline') }),

    /** How many accounts there are: travelers, airline owners and admins together. */
    accountCount: build.query({
      query: () => ({ url: '/api/users', params: { size: 1 } }),
      transformResponse: (page) => page.totalElements,
    }),

    /** One page of cities by name; with a keyword, the cities whose name or code contains it. */
    cities: build.query({
      query: ({ keyword, page = 0 }) =>
        keyword ? { url: '/api/cities/search', params: { keyword, page } } : { url: '/api/cities', params: { page } },
      providesTags: ['City'],
    }),
    /** For a select. SkyRoute flies to tens of cities, so one request holds them. */
    allCities: build.query({
      query: () => ({ url: '/api/cities', params: { size: 100 } }),
      transformResponse: (page) => page.content,
      providesTags: ['City'],
    }),
    // An airport carries its city, so a changed city changes the airports as well.
    saveCity: build.mutation({ query: save('/api/cities'), invalidatesTags: changed('City', 'Airport') }),
    deleteCity: build.mutation({ query: remove('/api/cities'), invalidatesTags: changed('City') }),
    saveAirport: build.mutation({ query: save('/api/airports'), invalidatesTags: changed('Airport') }),
    deleteAirport: build.mutation({ query: remove('/api/airports'), invalidatesTags: changed('Airport') }),
  }),
})
