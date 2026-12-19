import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { setUnauthorizedHandler, tokenStore } from '../api/client'
import { authApi, userApi } from '../api/endpoints'

// React Context shares the logged-in user with every page without passing props down.
const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(Boolean(tokenStore.get()))

  const logout = useCallback(() => {
    tokenStore.clear()
    setUser(null)
  }, [])

  // On first load, if a token is saved, ask the backend who it belongs to.
  useEffect(() => {
    setUnauthorizedHandler(() => setUser(null))
    if (!tokenStore.get()) return
    userApi.me()
      .then(setUser)
      .catch(() => logout())
      .finally(() => setLoading(false))
  }, [logout])

  const login = useCallback(async (credentials) => {
    const res = await authApi.login(credentials)
    tokenStore.set(res.token)
    setUser(res.user)
    return res.user
  }, [])

  const register = useCallback(async (details) => {
    const res = await authApi.register(details)
    tokenStore.set(res.token)
    setUser(res.user)
    return res.user
  }, [])

  // Guest mode: a temporary account with sample data, which can be saved later.
  const startGuest = useCallback(async () => {
    const res = await authApi.guest()
    tokenStore.set(res.token)
    setUser(res.user)
    return res.user
  }, [])

  const saveGuest = useCallback(async (details) => {
    const res = await userApi.claimGuest(details)
    tokenStore.set(res.token)
    setUser(res.user)
    return res.user
  }, [])

  const refreshUser = useCallback(async () => {
    const me = await userApi.me()
    setUser(me)
    return me
  }, [])

  const value = useMemo(
    () => ({ user, loading, login, register, logout, refreshUser, startGuest, saveGuest }),
    [user, loading, login, register, logout, refreshUser, startGuest, saveGuest],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}
