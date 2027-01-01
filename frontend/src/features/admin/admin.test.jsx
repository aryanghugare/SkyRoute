import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { pageOf } from '@/test/data'
import { openApp, sessionOf, stubGateway } from '@/test/helpers'

const ADMIN = sessionOf('ROLE_SYSTEM_ADMIN', 'Meera Nair')

const airline = (id, name, iataCode, status) => ({
  id,
  name,
  iataCode,
  icaoCode: `${iataCode}X`,
  country: 'India',
  alliance: null,
  supportEmail: `help@${name.split(' ')[0].toLowerCase()}.example`,
  status,
  createdAt: '2027-01-05T04:00:00Z',
})

test('an admin approves an airline that is waiting, after being asked once more', async () => {
  let list = [airline(3, 'Nimbus Air', 'N6', 'PENDING'), airline(1, 'Kestrel Air', 'K7', 'ACTIVE')]
  const requests = stubGateway({
    'GET /api/airlines': () => pageOf(list),
    'POST /api/airlines/3/approve': () => {
      list = [{ ...list[0], status: 'ACTIVE' }, list[1]]
      return list[0]
    },
  })
  // The start page of an admin is the list of airlines.
  const { router } = openApp('/admin', ADMIN)

  const waiting = (await screen.findByText('Nimbus Air')).closest('li')
  expect(router.state.location.pathname).toBe('/admin/airlines')
  expect(within(waiting).getByText('Waiting')).toBeInTheDocument()
  expect(within(waiting).getByText('India, help@nimbus.example')).toBeInTheDocument()
  // What can be done depends on the status: an approved airline can be suspended, not approved again.
  const approved = screen.getByText('Kestrel Air').closest('li')
  expect(within(approved).getByRole('button', { name: 'Suspend Kestrel Air' })).toBeInTheDocument()
  expect(within(approved).queryByRole('button', { name: /Approve/ })).not.toBeInTheDocument()

  await userEvent.click(within(waiting).getByRole('button', { name: 'Approve Nimbus Air' }))
  expect(requests.some(({ method }) => method === 'POST')).toBe(false)
  await userEvent.click(within(await screen.findByRole('alertdialog')).getByRole('button', { name: 'Approve' }))

  // The filter has options with the same words, so look at the badges only.
  await waitFor(() => expect(screen.queryByText('Waiting', { selector: 'span' })).not.toBeInTheDocument())
  expect(screen.getAllByText('Approved', { selector: 'span' })).toHaveLength(2)
})

test('a refused change of status is explained in the question itself', async () => {
  stubGateway({
    'GET /api/airlines': pageOf([airline(1, 'Kestrel Air', 'K7', 'ACTIVE')]),
    'POST /api/airlines/1/ban': { status: 409, body: { message: 'An airline that is BANNED cannot become BANNED' } },
  })
  openApp('/admin/airlines', ADMIN)

  await userEvent.click(await screen.findByRole('button', { name: 'Ban Kestrel Air' }))
  const question = await screen.findByRole('alertdialog')
  expect(within(question).getByText('The airline can never sell flights on SkyRoute again. This cannot be undone.')).toBeInTheDocument()
  await userEvent.click(within(question).getByRole('button', { name: 'Ban for good' }))
  expect(await within(question).findByRole('alert')).toHaveTextContent('An airline that is BANNED cannot become BANNED')
})

test('status and search narrow the list and stay in the address', async () => {
  const requests = stubGateway({
    'GET /api/airlines': (url) =>
      url.searchParams.get('status') === 'PENDING'
        ? pageOf([airline(3, 'Nimbus Air', 'N6', 'PENDING')])
        : pageOf([airline(3, 'Nimbus Air', 'N6', 'PENDING'), airline(1, 'Kestrel Air', 'K7', 'ACTIVE')], 41),
  })
  const { router } = openApp('/admin/airlines?page=2', ADMIN)

  expect(await screen.findByText('Page 2 of 3')).toBeInTheDocument()
  expect(requests.at(-1).url.searchParams.get('page')).toBe('1')

  await userEvent.selectOptions(screen.getByLabelText('Status'), 'Waiting')
  await waitFor(() => expect(screen.queryByText('Kestrel Air')).not.toBeInTheDocument())
  // A new filter starts at the first page again.
  expect(router.state.location.search).toBe('?status=PENDING')

  await userEvent.type(screen.getByLabelText('Name or code'), ' nimbus ')
  await userEvent.click(screen.getByRole('button', { name: 'Search' }))
  await waitFor(() => expect(router.state.location.search).toBe('?status=PENDING&q=nimbus'))
  await waitFor(() => expect(requests.at(-1).url.searchParams.get('keyword')).toBe('nimbus'))
})

test('the admin area is closed to other accounts', async () => {
  stubGateway({})
  openApp('/admin/airlines', sessionOf('ROLE_CUSTOMER'))
  expect(await screen.findByText('This page is not for your account')).toBeInTheDocument()
})
