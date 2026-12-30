import { createSlice } from '@reduxjs/toolkit'

const KEY = 'skyroute.session'

export const ROLES = {
  traveler: 'ROLE_CUSTOMER',
  airline: 'ROLE_AIRLINE_OWNER',
  admin: 'ROLE_SYSTEM_ADMIN',
}

/** Returns null if nobody is logged in or the token has expired. */
export function loadSession() {
  try {
    const saved = JSON.parse(localStorage.getItem(KEY))
    return saved && new Date(saved.expiresAt) > new Date() ? saved : null
  } catch {
    return null
  }
}

/** Keeps the login when the page is loaded again. Without storage it lasts as long as the tab. */
export function saveSession(session) {
  try {
    if (session) {
      localStorage.setItem(KEY, JSON.stringify(session))
    } else {
      localStorage.removeItem(KEY)
    }
  } catch {
    // Private mode with storage switched off: nothing to do.
  }
}

const session = createSlice({
  name: 'session',
  initialState: null,
  reducers: {
    loggedIn: (_, { payload: { token, expiresAt, user } }) => ({ token, expiresAt, user }),
    profileChanged: (state, { payload }) => ({ ...state, user: payload }),
    loggedOut: () => null,
  },
})

export const { loggedIn, loggedOut, profileChanged } = session.actions
export const sessionReducer = session.reducer
export const selectUser = (state) => state.session?.user ?? null
