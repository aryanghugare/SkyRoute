import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { openApp, sessionOf, stubGateway } from '@/test/helpers'

test('a changed name is saved and shown in the header', async () => {
  const session = sessionOf('ROLE_CUSTOMER')
  const requests = stubGateway({
    'PUT /api/users/profile': { ...session.user, fullName: 'Asha Kapoor', phone: '+919876543210' },
  })
  openApp('/profile', session)

  const name = await screen.findByLabelText('Full name')
  expect(screen.getByRole('button', { name: 'Save changes' })).toBeDisabled()
  await userEvent.clear(name)
  await userEvent.type(name, 'Asha Kapoor')
  await userEvent.type(screen.getByLabelText(/Mobile number/), '+91 98765 43210')
  await userEvent.click(screen.getByRole('button', { name: 'Save changes' }))

  expect(await screen.findByText('Your changes are saved.')).toBeInTheDocument()
  await waitFor(() => expect(screen.getByRole('link', { name: 'Asha Kapoor' })).toBeInTheDocument())
  expect(requests[0].body).toEqual({ fullName: 'Asha Kapoor', phone: '+919876543210' })
})
