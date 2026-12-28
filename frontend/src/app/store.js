import { configureStore } from '@reduxjs/toolkit'

import { api } from './api'
import { loadSession, saveSession, sessionReducer } from './session'

export function createStore(session = loadSession()) {
  const store = configureStore({
    reducer: { session: sessionReducer, [api.reducerPath]: api.reducer },
    middleware: (defaults) => defaults().concat(api.middleware),
    preloadedState: { session },
  })
  let last = session
  store.subscribe(() => {
    const { session: now } = store.getState()
    if (now !== last) {
      const personChanged = last?.user.id !== now?.user.id
      last = now
      saveSession(now)
      if (personChanged) {
        // What the last person loaded must not be shown to the next one.
        store.dispatch(api.util.resetApiState())
      }
    }
  })
  return store
}
