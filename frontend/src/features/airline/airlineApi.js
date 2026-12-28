import { api } from '@/app/api'

export const { useMyAirlineQuery, useRegisterAirlineMutation, useWithdrawAirlineMutation } = api.injectEndpoints({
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
  }),
})
