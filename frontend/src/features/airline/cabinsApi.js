import { api } from '@/app/api'

const changed = (...tags) => (_, error) => (error ? [] : tags)

export const {
  useCabinsQuery,
  useCabinQuery,
  useSaveCabinMutation,
  useDeleteCabinMutation,
  useSeatMapQuery,
  useSaveSeatMapMutation,
  useDeleteSeatMapMutation,
  useSaveSeatMutation,
} = api.injectEndpoints({
  endpoints: (build) => ({
    cabins: build.query({ query: (aircraftId) => `/api/cabin-classes/aircraft/${aircraftId}`, providesTags: ['Cabin'] }),
    cabin: build.query({ query: (id) => `/api/cabin-classes/${id}`, providesTags: ['Cabin'] }),
    saveCabin: build.mutation({
      query: ({ id, ...body }) => ({
        url: id ? `/api/cabin-classes/${id}` : '/api/cabin-classes',
        method: id ? 'PUT' : 'POST',
        body,
      }),
      invalidatesTags: changed('Cabin'),
    }),
    /** Takes the seat map with it. */
    deleteCabin: build.mutation({
      query: (id) => ({ url: `/api/cabin-classes/${id}`, method: 'DELETE' }),
      invalidatesTags: changed('Cabin', 'SeatMap'),
    }),
    /** Not found means that the cabin has no seat map yet. */
    seatMap: build.query({ query: (cabinId) => `/api/seat-maps/cabin-class/${cabinId}`, providesTags: ['SeatMap'] }),
    /** With an id all seats are made again: what was set on single seats is lost. */
    saveSeatMap: build.mutation({
      query: ({ id, ...body }) => ({ url: id ? `/api/seat-maps/${id}` : '/api/seat-maps', method: id ? 'PUT' : 'POST', body }),
      invalidatesTags: changed('SeatMap'),
    }),
    deleteSeatMap: build.mutation({
      query: (id) => ({ url: `/api/seat-maps/${id}`, method: 'DELETE' }),
      invalidatesTags: changed('SeatMap'),
    }),
    saveSeat: build.mutation({
      query: ({ id, ...body }) => ({ url: `/api/seats/${id}`, method: 'PUT', body }),
      invalidatesTags: changed('SeatMap'),
    }),
  }),
})
