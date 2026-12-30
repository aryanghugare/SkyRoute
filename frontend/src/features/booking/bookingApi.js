import { api } from '@/app/api'

export const {
  useDepartureQuery,
  useFaresQuery,
  useSeatsQuery,
  useMealsQuery,
  useExtrasQuery,
} = api.injectEndpoints({
  endpoints: (build) => ({
    departure: build.query({ query: (id) => `/api/flight-instances/${id}` }),
    fares: build.query({
      query: ({ flightId, cabin }) => ({ url: `/api/fares/flight/${flightId}`, params: { cabinClass: cabin } }),
      transformResponse: (fares) => [...fares].sort((a, b) => a.totalPrice - b.totalPrice),
    }),
    /** Others are booking too, so the seats are asked for again every time they are shown. */
    seats: build.query({
      query: ({ departureId, cabin }) => ({
        url: `/api/seat-instances/flight-instance/${departureId}`,
        params: { cabinClass: cabin },
      }),
      keepUnusedDataFor: 0,
    }),
    meals: build.query({ query: (flightId) => `/api/flight-meals/flight/${flightId}` }),
    extras: build.query({
      query: ({ flightId, cabin }) => ({
        url: `/api/flight-cabin-ancillaries/flight/${flightId}`,
        params: { cabinClass: cabin },
      }),
    }),
  }),
})
