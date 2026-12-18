import { Moon, Sun } from 'lucide-react'
import { useTheme } from '../context/ThemeContext'

/** Sun/moon button that switches between the light and dark themes. */
export default function ThemeToggle({ className = '' }) {
  const { theme, toggle } = useTheme()
  const dark = theme === 'dark'
  return (
    <button type="button" onClick={toggle} aria-label={dark ? 'Switch to light theme' : 'Switch to dark theme'} title={dark ? 'Light theme' : 'Dark theme'}
      className={`rounded-lg p-2 text-ink-300 transition-colors hover:bg-ink-700 hover:text-ink-100 ${className}`}>
      {dark ? <Sun className="h-[18px] w-[18px]" /> : <Moon className="h-[18px] w-[18px]" />}
    </button>
  )
}
