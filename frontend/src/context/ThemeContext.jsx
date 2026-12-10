import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { safeGet, safeSet } from '../lib/storage'

const ThemeContext = createContext(null)
const KEY = 'hireflow.theme'

export function ThemeProvider({ children }) {
  const [theme, setTheme] = useState(() => (safeGet(KEY) === 'light' ? 'light' : 'dark'))

  useEffect(() => {
    document.documentElement.classList.toggle('dark', theme === 'dark')
    safeSet(KEY, theme)
  }, [theme])

  const toggle = useCallback(() => setTheme((t) => (t === 'dark' ? 'light' : 'dark')), [])
  const value = useMemo(() => ({ theme, toggle, isDark: theme === 'dark' }), [theme, toggle])
  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>
}

export const useTheme = () => {
  const ctx = useContext(ThemeContext)
  if (!ctx) throw new Error('useTheme must be used inside <ThemeProvider>')
  return ctx
}
