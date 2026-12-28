import { render } from '@testing-library/react'
import { Provider } from 'react-redux'
import { createMemoryRouter, RouterProvider } from 'react-router'

import { createStore } from '@/app/store'
import { routes } from '@/routes'

/** Opens the whole app at a path, logged in if a session is given. */
export function openApp(path, session = null) {
  const store = createStore(session)
  const router = createMemoryRouter(routes, { initialEntries: [path] })
  render(
    <Provider store={store}>
      <RouterProvider router={router} />
    </Provider>,
  )
  return { store, router }
}

export const sessionOf = (role, fullName = 'Asha Rao') => ({
  token: 'token',
  expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
  user: { id: 1, fullName, email: 'asha@example.com', role },
})

/**
 * Answers requests instead of the gateway. answers maps "METHOD /path" to data, or to
 * { status, body } for an error. Returns the list of requests that were made.
 */
export function stubGateway(answers) {
  const requests = []
  vi.stubGlobal('fetch', async (request) => {
    const url = new URL(request.url)
    const text = await request.clone().text()
    requests.push({ method: request.method, url, headers: request.headers, body: text ? JSON.parse(text) : null })
    const answer = answers[`${request.method} ${url.pathname}`]
    if (answer === undefined) {
      throw new Error(`No answer for ${request.method} ${url.pathname}`)
    }
    const value = typeof answer === 'function' ? answer(url) : answer
    const failed = value?.status >= 400
    return new Response(JSON.stringify(failed ? value.body : { success: true, message: 'OK', data: value }), {
      status: failed ? value.status : 200,
      headers: { 'Content-Type': 'application/json' },
    })
  })
  return requests
}
