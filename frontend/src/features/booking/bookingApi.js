import { api } from '@/app/api'

export const {
  useDepartureQuery,
  useFaresQuery,
  useSeatsQuery,
  useMealsQuery,
  useExtrasQuery,
  useCreateBookingMutation,
  useBookingQuery,
  useMyBookingsQuery,
  useBookingHistoryQuery,
  useCancelBookingMutation,
  useInitiatePaymentMutation,
  useVerifyPaymentMutation,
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
    createBooking: build.mutation({
      query: (body) => ({ url: '/api/bookings', method: 'POST', body }),
      invalidatesTags: (_, error) => (error ? [] : ['Booking']),
    }),
    booking: build.query({ query: (id) => `/api/bookings/${id}`, providesTags: ['Booking'] }),
    myBookings: build.query({ query: (params) => ({ url: '/api/bookings', params }), providesTags: ['Booking'] }),
    bookingHistory: build.query({ query: (id) => `/api/bookings/${id}/history`, providesTags: ['Booking'] }),
    /** Possible until it is paid. */
    cancelBooking: build.mutation({
      query: (id) => ({ url: `/api/bookings/${id}/cancel`, method: 'PATCH' }),
      invalidatesTags: ['Booking'],
    }),
    /** Asking again returns the same Razorpay order, so nobody can pay twice. */
    initiatePayment: build.mutation({ query: (id) => ({ url: `/api/bookings/${id}/payment`, method: 'POST' }) }),
    verifyPayment: build.mutation({
      query: ({ razorpayOrderId, razorpayPaymentId, razorpaySignature }) => ({
        url: '/api/payments/verify',
        method: 'POST',
        body: { razorpayOrderId, razorpayPaymentId, razorpaySignature },
      }),
      invalidatesTags: (_, error) => (error ? [] : ['Booking']),
    }),
  }),
})
