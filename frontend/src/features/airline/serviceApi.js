import { api } from '@/app/api'

const changed = (...tags) => (_, error) => (error ? [] : tags)
const save = (path) => ({ id, ...body }) => ({ url: id ? `${path}/${id}` : path, method: id ? 'PUT' : 'POST', body })
const remove = (path) => (id) => ({ url: `${path}/${id}`, method: 'DELETE' })

export const {
  useMealsQuery,
  useSaveMealMutation,
  useDeleteMealMutation,
  useFlightMealsQuery,
  useSaveFlightMealMutation,
  useDeleteFlightMealMutation,
  useExtrasCatalogQuery,
  useSaveExtraMutation,
  useDeleteExtraMutation,
  useCoveragesQuery,
  useSaveCoverageMutation,
  useDeleteCoverageMutation,
  useFlightExtrasQuery,
  useSaveFlightExtraMutation,
  useDeleteFlightExtraMutation,
  useSalesQuery,
  useAuditQuery,
} = api.injectEndpoints({
  endpoints: (build) => ({
    /** The meals the airline can serve. A flight offers some of them, each at its own price. */
    meals: build.query({ query: () => '/api/meals', providesTags: ['Meal'] }),
    saveMeal: build.mutation({ query: save('/api/meals'), invalidatesTags: changed('Meal', 'FlightMeal') }),
    deleteMeal: build.mutation({ query: remove('/api/meals'), invalidatesTags: changed('Meal') }),
    /** Also the meals that are hidden from travelers right now. */
    flightMeals: build.query({ query: (flightId) => `/api/flight-meals/flight/${flightId}/all`, providesTags: ['FlightMeal'] }),
    saveFlightMeal: build.mutation({ query: save('/api/flight-meals'), invalidatesTags: changed('FlightMeal') }),
    deleteFlightMeal: build.mutation({ query: remove('/api/flight-meals'), invalidatesTags: changed('FlightMeal') }),

    /** Extra bags, insurance, special services and upgrades. */
    extrasCatalog: build.query({ query: () => '/api/ancillaries', providesTags: ['Extra'] }),
    saveExtra: build.mutation({ query: save('/api/ancillaries'), invalidatesTags: changed('Extra', 'FlightExtra') }),
    deleteExtra: build.mutation({ query: remove('/api/ancillaries'), invalidatesTags: changed('Extra') }),
    /** What an insurance pays for. */
    coverages: build.query({
      query: (extraId) => `/api/insurance-coverages/ancillary/${extraId}`,
      providesTags: ['Coverage'],
    }),
    saveCoverage: build.mutation({
      query: save('/api/insurance-coverages'),
      invalidatesTags: changed('Coverage', 'FlightExtra'),
    }),
    deleteCoverage: build.mutation({
      query: remove('/api/insurance-coverages'),
      invalidatesTags: changed('Coverage', 'FlightExtra'),
    }),
    flightExtras: build.query({
      query: (flightId) => `/api/flight-cabin-ancillaries/flight/${flightId}/all`,
      providesTags: ['FlightExtra'],
    }),
    saveFlightExtra: build.mutation({
      query: save('/api/flight-cabin-ancillaries'),
      invalidatesTags: changed('FlightExtra'),
    }),
    deleteFlightExtra: build.mutation({
      query: remove('/api/flight-cabin-ancillaries'),
      invalidatesTags: changed('FlightExtra'),
    }),

    /** Confirmed bookings: today, this month, the last 30 days and the last 12 months. */
    sales: build.query({ query: () => '/api/bookings/airline/statistics', keepUnusedDataFor: 0 }),
    /** Who did what to which booking, newest first. */
    audit: build.query({
      query: ({ action, page }) => ({ url: '/api/bookings/airline/audit', params: { action, page, size: 20 } }),
      keepUnusedDataFor: 0,
    }),
  }),
})
