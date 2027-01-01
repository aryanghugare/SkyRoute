import { Moon, Sun } from 'lucide-react'

import { useTheme } from '@/lib/theme'

/** Switches between the light and the dark theme. The label says what a press does. */
export function ThemeToggle() {
  const [theme, toggle] = useTheme()
  const dark = theme === 'dark'
  return (
    <button
      type="button"
      className="hover:bg-sky-soft flex size-11 shrink-0 items-center justify-center rounded-md"
      aria-label={dark ? 'Use the light theme' : 'Use the dark theme'}
      title={dark ? 'Light theme' : 'Dark theme'}
      onClick={toggle}
    >
      {dark ? <Sun aria-hidden /> : <Moon aria-hidden />}
    </button>
  )
}
