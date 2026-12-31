import { api } from '@/app/api'

const changed = (_, error) => (error ? [] : ['Fare'])

/** One call for a part of a fare that is added without an id and changed with one. */
const save = (path) => ({ id, ...body }) => ({ url: id ? `${path}/${id}` : path, method: id ? 'PUT' : 'POST', body })
const remove = (path) => (id) => ({ url: `${path}/${id}`, method: 'DELETE' })

export const {
  useFaresQuery,
  useFareQuery,
  useSaveFareMutation,
  useDeleteFareMutation,
  useSaveFareRulesMutation,
  useDeleteFareRulesMutation,
  useSaveBaggageMutation,
  useDeleteBaggageMutation,
} = api.injectEndpoints({
  endpoints: (build) => ({
    /** Every fare comes with its rules and its baggage policy, if it has them. */
    fares: build.query({ query: () => '/api/fares', providesTags: ['Fare'] }),
    fare: build.query({ query: (id) => `/api/fares/${id}`, providesTags: ['Fare'] }),
    saveFare: build.mutation({ query: save('/api/fares'), invalidatesTags: changed }),
    deleteFare: build.mutation({ query: remove('/api/fares'), invalidatesTags: changed }),
    saveFareRules: build.mutation({ query: save('/api/fare-rules'), invalidatesTags: changed }),
    deleteFareRules: build.mutation({ query: remove('/api/fare-rules'), invalidatesTags: changed }),
    saveBaggage: build.mutation({ query: save('/api/baggage-policies'), invalidatesTags: changed }),
    deleteBaggage: build.mutation({ query: remove('/api/baggage-policies'), invalidatesTags: changed }),
  }),
})
