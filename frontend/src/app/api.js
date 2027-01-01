import { createApi, fetchBaseQuery } from '@reduxjs/toolkit/query/react'

import { loggedOut } from './session'

const request = fetchBaseQuery({
  baseUrl: import.meta.env.VITE_API_URL ?? 'http://localhost:8080',
  timeout: 15_000,
  prepareHeaders: (headers, { getState }) => {
    const token = getState().session?.token
    if (token) {
      headers.set('Authorization', `Bearer ${token}`)
    }
  },
})

/** Every answer is { success, message, data }: hand on data only. A refused token ends the session. */
async function gateway(args, store, extra) {
  const tokenUsed = store.getState().session?.token
  const result = await request(args, store, extra)
  if (result.error) {
    if (result.error.status === 401 && tokenUsed && tokenUsed === store.getState().session?.token) {
      store.dispatch(loggedOut())
    }
    return result
  }
  return { ...result, data: result.data?.data ?? null }
}

/** Features add their endpoints with api.injectEndpoints, next to the pages that use them. */
export const api = createApi({
  baseQuery: gateway,
  tagTypes: ['MyAirline', 'Booking', 'Aircraft', 'Flight', 'Schedule', 'Departure', 'Cabin', 'SeatMap', 'Fare', 'Meal', 'FlightMeal', 'Extra', 'Coverage', 'FlightExtra', 'Airline', 'City', 'Airport'],
  endpoints: () => ({}),
})
