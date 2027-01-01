import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'

import { openApp, stubGateway } from '@/test/helpers'

afterEach(() => delete document.documentElement.dataset.theme)

test('the theme button switches to dark and back, and remembers the choice', async () => {
  stubGateway({ 'GET /api/airports': [] })
  openApp('/')

  await userEvent.click(screen.getAllByRole('button', { name: 'Use the dark theme' })[0])
  expect(document.documentElement.dataset.theme).toBe('dark')
  expect(localStorage.getItem('skyroute.theme')).toBe('dark')

  // Both buttons, the one of the desktop header and the one next to the phone menu, follow.
  const back = screen.getAllByRole('button', { name: 'Use the light theme' })
  expect(back).toHaveLength(2)
  await userEvent.click(back[1])
  expect(document.documentElement.dataset.theme).toBe('light')
  expect(localStorage.getItem('skyroute.theme')).toBe('light')
})

test('a page that opened dark says so on the button', () => {
  document.documentElement.dataset.theme = 'dark'
  stubGateway({ 'GET /api/airports': [] })
  openApp('/')
  expect(screen.getAllByRole('button', { name: 'Use the light theme' })).toHaveLength(2)
})
