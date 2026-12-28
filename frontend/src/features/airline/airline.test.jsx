import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { openApp, sessionOf, stubGateway } from '@/test/helpers'

const OWNER = sessionOf('ROLE_AIRLINE_OWNER', 'Kabir Mehta')
const NONE = { status: 404, body: { message: 'You have not registered an airline yet' } }
const AIRLINE = { id: 1, name: 'Kestrel Air', iataCode: 'K7', icaoCode: 'KTR', country: 'India', status: 'PENDING' }

test('a new owner registers an airline, waits for approval and can withdraw', async () => {
  let airline = NONE
  const requests = stubGateway({
    'GET /api/airlines/mine': () => airline,
    'POST /api/airlines': () => (airline = AIRLINE),
    'DELETE /api/airlines/mine': () => {
      airline = NONE
      return null
    },
  })
  openApp('/airline', OWNER)

  await userEvent.type(await screen.findByLabelText('Airline name'), 'Kestrel Air')
  await userEvent.type(screen.getByLabelText('IATA code'), 'k7')
  await userEvent.type(screen.getByLabelText('ICAO code'), 'ktr')
  await userEvent.click(screen.getByRole('button', { name: 'Send for approval' }))

  expect(await screen.findByText('Waiting for approval')).toBeInTheDocument()
  expect(requests.find(({ method }) => method === 'POST').body).toEqual({
    name: 'Kestrel Air',
    country: 'India',
    iataCode: 'K7',
    icaoCode: 'KTR',
  })

  await userEvent.click(screen.getByRole('button', { name: 'Withdraw application' }))
  await userEvent.click(screen.getByRole('button', { name: 'Withdraw' }))
  expect(await screen.findByRole('heading', { name: 'Register your airline' })).toBeInTheDocument()
})

test('a code that is taken keeps the form filled in', async () => {
  stubGateway({
    'GET /api/airlines/mine': NONE,
    'POST /api/airlines': { status: 409, body: { message: 'IATA code K7 is already taken' } },
  })
  openApp('/airline', OWNER)

  await userEvent.type(await screen.findByLabelText('Airline name'), 'Kestrel Air')
  await userEvent.type(screen.getByLabelText('IATA code'), 'K7')
  await userEvent.type(screen.getByLabelText('ICAO code'), 'KTR')
  await userEvent.click(screen.getByRole('button', { name: 'Send for approval' }))

  expect(await screen.findByText('IATA code K7 is already taken')).toBeInTheDocument()
  expect(screen.getByLabelText('Airline name')).toHaveValue('Kestrel Air')
})

test('the page needs the right account', async () => {
  stubGateway({})
  const { router } = openApp('/airline')
  await waitFor(() => expect(router.state.location.pathname).toBe('/login'))
  expect(router.state.location.state).toEqual({ from: '/airline' })
})

test('travelers are told that the page is not for them', async () => {
  stubGateway({})
  openApp('/airline', sessionOf('ROLE_CUSTOMER'))
  expect(await screen.findByText('This page is not for your account')).toBeInTheDocument()
})
