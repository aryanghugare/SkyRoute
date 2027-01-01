import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { DELHI, MUMBAI, pageOf } from '@/test/data'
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
  openApp('/admin/airlines', ADMIN)

  const waiting = (await screen.findByText('Nimbus Air')).closest('li')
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

const CITIES = [
  { id: 11, name: 'Pune', cityCode: 'PNQ', countryCode: 'IN', countryName: 'India', regionCode: 'MH' },
  { id: 12, name: 'Singapore', cityCode: 'SIN', countryCode: 'SG', countryName: 'Singapore', regionCode: null },
]

test('the overview counts everything and leads to the airlines that wait', async () => {
  const totals = { PENDING: 1, ACTIVE: 4, SUSPENDED: 0, BANNED: 2 }
  stubGateway({
    'GET /api/airlines': (url) => {
      const status = url.searchParams.get('status')
      return pageOf(status === 'PENDING' ? [airline(3, 'Nimbus Air', 'N6', 'PENDING')] : [], totals[status])
    },
    'GET /api/users': pageOf([], 39),
    'GET /api/cities': pageOf(CITIES, 12),
    'GET /api/airports': [DELHI, MUMBAI],
  })
  openApp('/admin', ADMIN)

  expect(await screen.findByText('4 approved')).toBeInTheDocument()
  const tile = (label) => screen.getByText(label, { selector: 'dt, dt a' }).closest('div')
  await waitFor(() => expect(tile('Airlines')).toHaveTextContent('7'))
  expect(tile('Accounts')).toHaveTextContent('39')
  expect(tile('Cities')).toHaveTextContent('12')
  expect(tile('Airports')).toHaveTextContent('2')

  expect(screen.getByText('Nimbus Air')).toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Review 1 airline' })).toHaveAttribute('href', '/admin/airlines?status=PENDING')
  expect(screen.getByRole('link', { name: 'Banned' })).toHaveAttribute('href', '/admin/airlines?status=BANNED')
})

test('a city is added with the name of its country, and a city with airports stays', async () => {
  const requests = stubGateway({
    'GET /api/cities': pageOf(CITIES),
    'GET /api/cities/search': pageOf([CITIES[0]]),
    'POST /api/cities': { id: 13 },
    'DELETE /api/cities/11': { status: 409, body: { message: 'Pune still has airports; delete them first' } },
  })
  const { router } = openApp('/admin/cities', ADMIN)

  expect(await screen.findByText('India (IN), region MH')).toBeInTheDocument()
  await userEvent.type(screen.getByLabelText('Name or code'), 'pun')
  await userEvent.click(screen.getByRole('button', { name: 'Search' }))
  await waitFor(() => expect(screen.queryByText('Singapore', { selector: 'span' })).not.toBeInTheDocument())
  expect(requests.at(-1).url.searchParams.get('keyword')).toBe('pun')

  await userEvent.click(screen.getByRole('button', { name: 'Delete Pune' }))
  const question = await screen.findByRole('alertdialog')
  await userEvent.click(within(question).getByRole('button', { name: 'Delete' }))
  expect(await within(question).findByRole('alert')).toHaveTextContent('Pune still has airports; delete them first')
  await userEvent.click(within(question).getByRole('button', { name: 'Keep it' }))

  await userEvent.click(screen.getByRole('link', { name: 'Add city' }))
  await userEvent.type(await screen.findByLabelText('Name'), 'Dubai')
  await userEvent.type(screen.getByLabelText(/^City code/), 'dxb')
  await userEvent.click(screen.getByRole('button', { name: 'Add city' }))
  expect(await screen.findByText('Choose the country')).toBeInTheDocument()
  await userEvent.selectOptions(screen.getByLabelText('Country'), 'United Arab Emirates')
  await userEvent.click(screen.getByRole('button', { name: 'Add city' }))

  await waitFor(() => expect(router.state.location.pathname).toBe('/admin/cities'))
  expect(requests.find(({ method }) => method === 'POST').body).toEqual({
    name: 'Dubai',
    cityCode: 'DXB',
    countryCode: 'AE',
    countryName: 'United Arab Emirates',
    regionCode: null,
  })
})

test('airports are found as you type, and one is changed', async () => {
  const requests = stubGateway({
    'GET /api/airports': [{ ...DELHI, city: { ...DELHI.city, id: 21 } }, MUMBAI],
    'GET /api/cities': pageOf([{ id: 21, name: 'Delhi', countryName: 'India' }, ...CITIES]),
    'PUT /api/airports/1': DELHI,
  })
  const { router } = openApp('/admin/airports', ADMIN)

  expect(await screen.findByText('2 airports')).toBeInTheDocument()
  await userEvent.type(screen.getByLabelText('Code, name, city or country'), 'indira')
  expect(screen.getByText('1 airport')).toBeInTheDocument()
  expect(screen.queryByText('BOM')).not.toBeInTheDocument()

  await userEvent.click(screen.getByRole('link', { name: 'Edit DEL' }))
  expect(await screen.findByLabelText('IATA code')).toHaveValue('DEL')
  await waitFor(() => expect(screen.getByLabelText('City')).toHaveValue('21'))
  expect(screen.getByLabelText('Time zone')).toHaveValue('Asia/Kolkata')

  await userEvent.type(screen.getByLabelText(/^Latitude/), '91')
  await userEvent.click(screen.getByRole('button', { name: 'Save changes' }))
  expect(await screen.findByText('Between -90 and 90')).toBeInTheDocument()
  await userEvent.clear(screen.getByLabelText(/^Latitude/))
  await userEvent.type(screen.getByLabelText(/^Latitude/), '28.556')
  await userEvent.click(screen.getByRole('button', { name: 'Save changes' }))

  await waitFor(() => expect(router.state.location.pathname).toBe('/admin/airports'))
  expect(requests.find(({ method }) => method === 'PUT').body).toEqual({
    iataCode: 'DEL',
    name: 'Indira Gandhi International',
    cityId: 21,
    timeZone: 'Asia/Kolkata',
    street: null,
    postalCode: null,
    latitude: 28.556,
    longitude: null,
  })
})
