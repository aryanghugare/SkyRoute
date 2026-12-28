import { sessionOf, stubGateway } from '@/test/helpers'

import { api } from './api'
import { loggedIn, loadSession } from './session'
import { createStore } from './store'

const testApi = api.injectEndpoints({ endpoints: (build) => ({ ping: build.query({ query: () => '/api/ping' }) }) })

test('a login survives a reload until the token expires', () => {
  createStore().dispatch(loggedIn(sessionOf('ROLE_CUSTOMER')))
  expect(loadSession().user.fullName).toBe('Asha Rao')

  createStore().dispatch(loggedIn({ ...sessionOf('ROLE_CUSTOMER'), expiresAt: '2020-01-01T00:00:00Z' }))
  expect(loadSession()).toBeNull()
})

test('requests carry the token, and a refused token logs out', async () => {
  const requests = stubGateway({ 'GET /api/ping': { status: 401, body: { message: 'Expired' } } })
  const store = createStore(sessionOf('ROLE_CUSTOMER'))

  await store.dispatch(testApi.endpoints.ping.initiate())

  expect(requests[0].headers.get('Authorization')).toBe('Bearer token')
  expect(store.getState().session).toBeNull()
  expect(loadSession()).toBeNull()
})
