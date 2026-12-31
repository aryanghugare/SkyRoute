import { api } from '@/app/api'

const changed = (...tags) => (_, error) => (error ? [] : tags)

export const {
  useFlightsQuery,
  useSaveFlightMutation,
  useSetFlightActiveMutation,
  useDeleteFlightMutation,
  useSchedulesQuery,
  useCreateScheduleMutation,
  useStopScheduleMutation,
  useDeparturesQuery,
  useOwnDepartureQuery,
  useSaveDepartureMutation,
} = api.injectEndpoints({
  endpoints: (build) => ({
    /** An airline has tens of flights, not thousands: one page holds them all. */
    flights: build.query({
      query: () => ({ url: '/api/flights', params: { size: 100 } }),
      transformResponse: (page) => page.content,
      providesTags: ['Flight'],
    }),
    saveFlight: build.mutation({
      query: ({ id, ...body }) => ({ url: id ? `/api/flights/${id}` : '/api/flights', method: id ? 'PUT' : 'POST', body }),
      invalidatesTags: changed('Flight'),
    }),
    /** An inactive flight gets no new departures; the ones it has stay. */
    setFlightActive: build.mutation({
      query: ({ id, active }) => ({ url: `/api/flights/${id}/active`, method: 'PATCH', params: { value: active } }),
      invalidatesTags: changed('Flight'),
    }),
    deleteFlight: build.mutation({
      query: (id) => ({ url: `/api/flights/${id}`, method: 'DELETE' }),
      invalidatesTags: changed('Flight'),
    }),
    schedules: build.query({ query: () => '/api/flight-schedules', providesTags: ['Schedule'] }),
    /** Answers with the schedule, how many departures it made and the dates it had to skip. */
    createSchedule: build.mutation({
      query: (body) => ({ url: '/api/flight-schedules', method: 'POST', body }),
      invalidatesTags: changed('Schedule', 'Departure'),
    }),
    /** Cancels what is still to come, except departures that have bookings. */
    stopSchedule: build.mutation({
      query: (id) => ({ url: `/api/flight-schedules/${id}`, method: 'DELETE' }),
      invalidatesTags: changed('Schedule', 'Departure'),
    }),
    departures: build.query({
      query: ({ date, flightId, page }) => ({ url: '/api/flight-instances', params: { date, flightId, page, size: 20 } }),
      providesTags: ['Departure'],
    }),
    ownDeparture: build.query({ query: (id) => `/api/flight-instances/${id}`, providesTags: ['Departure'] }),
    saveDeparture: build.mutation({
      query: ({ id, ...body }) => ({ url: `/api/flight-instances/${id}`, method: 'PUT', body }),
      invalidatesTags: changed('Departure'),
    }),
  }),
})
