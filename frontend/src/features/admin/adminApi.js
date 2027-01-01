import { api } from '@/app/api'

const changed = (...tags) => (_, error) => (error ? [] : tags)
const decide = (decision) => (id) => ({ url: `/api/airlines/${id}/${decision}`, method: 'POST' })

export const { useAirlinesQuery, useApproveAirlineMutation, useSuspendAirlineMutation, useBanAirlineMutation } =
  api.injectEndpoints({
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
    }),
  })
