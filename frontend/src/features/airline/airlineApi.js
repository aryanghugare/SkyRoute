import { api } from '@/app/api'

export const {
  useMyAirlineQuery,
  useRegisterAirlineMutation,
  useWithdrawAirlineMutation,
  useAircraftQuery,
  useSaveAircraftMutation,
  useRetireAircraftMutation,
  useRouteCountQuery,
  useDeparturesAheadQuery,
} = api.injectEndpoints({
  endpoints: (build) => ({
    myAirline: build.query({ query: () => '/api/airlines/mine', providesTags: ['MyAirline'] }),
    registerAirline: build.mutation({
      query: (body) => ({ url: '/api/airlines', method: 'POST', body }),
      invalidatesTags: (_, error) => (error ? [] : ['MyAirline']),
    }),
    /** Possible until the airline is approved. */
    withdrawAirline: build.mutation({
      query: () => ({ url: '/api/airlines/mine', method: 'DELETE' }),
      invalidatesTags: ['MyAirline'],
    }),
    aircraft: build.query({ query: () => '/api/aircrafts', providesTags: ['Aircraft'] }),
    /** With an id the aircraft is changed, without one it is added. */
    saveAircraft: build.mutation({
      query: ({ id, ...body }) => ({ url: id ? `/api/aircrafts/${id}` : '/api/aircrafts', method: id ? 'PUT' : 'POST', body }),
      invalidatesTags: (_, error) => (error ? [] : ['Aircraft']),
    }),
    /** A retired aircraft stays in the list: flights of the past still refer to it. */
    retireAircraft: build.mutation({
      query: (id) => ({ url: `/api/aircrafts/${id}`, method: 'DELETE' }),
      invalidatesTags: (_, error) => (error ? [] : ['Aircraft']),
    }),
    routeCount: build.query({
      query: () => ({ url: '/api/flights', params: { size: 1 } }),
      transformResponse: (page) => page.totalElements,
      providesTags: ['Flight'],
    }),
    /** The departures of some days, one list per day: the server filters by one day at a time. */
    departuresAhead: build.query({
      async queryFn(days, _api, _extra, request) {
        const answers = await Promise.all(
          days.map((date) => request({ url: '/api/flight-instances', params: { date, size: 100 } })),
        )
        const failed = answers.find((answer) => answer.error)
        if (failed) {
          return { error: failed.error }
        }
        return { data: answers.map((answer, index) => ({ date: days[index], departures: answer.data.content })) }
      },
      providesTags: ['Departure'],
      keepUnusedDataFor: 0,
    }),
  }),
})
