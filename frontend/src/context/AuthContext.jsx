import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { authApi } from '../api/auth'
import { TOKEN_KEY, USER_KEY } from '../api/client'
import { safeGet, safeRemove, safeSet } from '../lib/storage'

const AuthContext = createContext(null)

function readUser() {
  try {
    const raw = safeGet(USER_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => (safeGet(TOKEN_KEY) ? readUser() : null))
  const [loading, setLoading] = useState(() => Boolean(safeGet(TOKEN_KEY)))

  const persist = useCallback((u) => {
    setUser(u)
    if (u) safeSet(USER_KEY, JSON.stringify(u))
    else safeRemove(USER_KEY)
  }, [])

  // Validate the stored token once on startup.
  useEffect(() => {
    if (!safeGet(TOKEN_KEY)) return
    let cancelled = false
    authApi
      .me()
      .then((u) => !cancelled && persist(u))
      .catch(() => {
        if (cancelled) return
        safeRemove(TOKEN_KEY)
        persist(null)
      })
      .finally(() => !cancelled && setLoading(false))
    return () => { cancelled = true }
  }, [persist])

  const login = useCallback(async (email, password) => {
    const res = await authApi.login({ email, password })
    safeSet(TOKEN_KEY, res.token)
    persist(res.user)
    return res.user
  }, [persist])

  const clear = useCallback(() => {
    safeRemove(TOKEN_KEY)
    persist(null)
  }, [persist])

  const logout = useCallback(async () => {
    try { await authApi.logout() } catch { /* token may already be invalid */ }
    clear()
  }, [clear])

  const value = useMemo(
    () => ({ user, loading, isAuthenticated: Boolean(user), login, logout, clear, setUser: persist }),
    [user, loading, login, logout, clear, persist],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = () => {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}
