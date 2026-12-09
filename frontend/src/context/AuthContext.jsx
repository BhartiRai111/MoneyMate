import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { refreshSession, setAccessToken, setAuthFailureHandler } from '@/services/apiClient'
import { authService } from '@/services/authService'
import { useTheme } from '@/context/ThemeContext'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true) // true while we check for an existing session on page load
  const { setTheme } = useTheme()

  // On page load the access token is gone (memory only), so ask the backend for a new one
  // using the HttpOnly refresh cookie. No cookie / expired cookie -> simply logged out.
  useEffect(() => {
    let active = true
    refreshSession()
      .then((data) => {
        if (active) setUser(data.user)
      })
      .catch(() => {})
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [])

  // Use the theme saved on the account.
  useEffect(() => {
    if (user?.theme) setTheme(user.theme.toLowerCase())
  }, [user?.id, user?.theme, setTheme])

  const clearSession = useCallback(() => {
    setAccessToken(null)
    setUser(null)
  }, [])

  useEffect(() => {
    setAuthFailureHandler(clearSession)
  }, [clearSession])

  const signIn = useCallback((data) => {
    setAccessToken(data.accessToken)
    setUser(data.user)
  }, [])

  const signOut = useCallback(async () => {
    try {
      await authService.logout()
    } catch {
      /* even if the call fails, log out locally */
    }
    clearSession()
  }, [clearSession])

  const value = useMemo(
    () => ({ user, loading, isAuthenticated: !!user, signIn, signOut, updateUser: setUser }),
    [user, loading, signIn, signOut],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}
