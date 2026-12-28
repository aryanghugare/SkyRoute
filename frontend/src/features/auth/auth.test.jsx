import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { openApp, sessionOf, stubGateway } from '@/test/helpers'

const type = async (label, text) => userEvent.type(await screen.findByLabelText(label), text)
const press = async (name) => userEvent.click(await screen.findByRole('button', { name }))

test('logging in opens the page that asked for it', async () => {
  const requests = stubGateway({ 'POST /auth/login': sessionOf('ROLE_CUSTOMER') })
  const { router } = openApp({ pathname: '/login', state: { from: '/somewhere?x=1' } })

  await type('Email', ' asha@example.com ')
  await type('Password', 'secret-123')
  await press('Log in')

  await waitFor(() => expect(router.state.location.pathname).toBe('/somewhere'))
  expect(router.state.location.search).toBe('?x=1')
  expect(requests[0].body).toEqual({ email: 'asha@example.com', password: 'secret-123' })
})

test('a wrong password shows the message of the server and keeps the form', async () => {
  stubGateway({ 'POST /auth/login': { status: 401, body: { message: 'Wrong email or password' } } })
  openApp('/login')

  await type('Email', 'asha@example.com')
  await type('Password', 'wrong-pass')
  await press('Log in')

  expect(await screen.findByRole('alert')).toHaveTextContent('Wrong email or password')
  expect(screen.getByLabelText('Email')).toHaveValue('asha@example.com')
})

test('sign-up checks the form before it asks the server', async () => {
  const requests = stubGateway({ 'POST /auth/signup': sessionOf('ROLE_AIRLINE_OWNER') })
  const { store } = openApp('/signup?for=airline')

  await press('Create account')
  expect(await screen.findByText('Enter your full name')).toBeInTheDocument()
  expect(requests).toHaveLength(0)

  await type('Full name', 'Kabir Mehta')
  await type('Email', 'kabir@example.com')
  await type(/Mobile number/, '+91 98765-43210')
  await type('Password', 'secret-123')
  await press('Create account')

  await waitFor(() => expect(store.getState().session).not.toBeNull())
  expect(requests[0].body).toEqual({
    role: 'ROLE_AIRLINE_OWNER',
    fullName: 'Kabir Mehta',
    email: 'kabir@example.com',
    phone: '+919876543210',
    password: 'secret-123',
  })
})

test('logging out works even if the server does not answer', async () => {
  stubGateway({ 'POST /auth/logout': { status: 503, body: { message: 'Down' } } })
  const { store } = openApp('/', sessionOf('ROLE_CUSTOMER'))

  await press('Log out')

  await waitFor(() => expect(store.getState().session).toBeNull())
  expect(screen.getByRole('link', { name: 'Log in' })).toBeInTheDocument()
})
