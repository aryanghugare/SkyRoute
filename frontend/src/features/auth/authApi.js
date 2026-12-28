import { api } from '@/app/api'
import { loggedIn, loggedOut } from '@/app/session'

/** Both answer with { token, expiresAt, user }. */
async function startSession(_, { dispatch, queryFulfilled }) {
  try {
    dispatch(loggedIn((await queryFulfilled).data))
  } catch {
    // The form shows the error.
  }
}

export const { useLoginMutation, useSignupMutation, useLogoutMutation } = api.injectEndpoints({
  endpoints: (build) => ({
    login: build.mutation({
      query: (body) => ({ url: '/auth/login', method: 'POST', body }),
      onQueryStarted: startSession,
    }),
    signup: build.mutation({
      query: (body) => ({ url: '/auth/signup', method: 'POST', body }),
      onQueryStarted: startSession,
    }),
    logout: build.mutation({
      query: () => ({ url: '/auth/logout', method: 'POST' }),
      async onQueryStarted(_, { dispatch, queryFulfilled }) {
        try {
          await queryFulfilled
        } catch {
          // Even if the server cannot be reached, this device forgets the login.
        }
        dispatch(loggedOut())
      },
    }),
  }),
})
