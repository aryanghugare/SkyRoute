import { useSyncExternalStore } from 'react'

const KEY = 'skyroute.theme'
const listeners = new Set()

const current = () => (document.documentElement.dataset.theme === 'dark' ? 'dark' : 'light')

function subscribe(listener) {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

/** Light or dark, as index.html set it when the page opened, and the function that switches it. */
export function useTheme() {
  const theme = useSyncExternalStore(subscribe, current)
  return [theme, () => setTheme(theme === 'dark' ? 'light' : 'dark')]
}

/** A choice made here wins over the setting of the device from then on. */
export function setTheme(theme) {
  document.documentElement.dataset.theme = theme
  try {
    localStorage.setItem(KEY, theme)
  } catch {
    // Private mode with storage switched off: the choice lasts until the page is closed.
  }
  listeners.forEach((listener) => listener())
}
