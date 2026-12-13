import { createContext, useContext, useMemo, useState } from 'react'
import { authApi } from '../services/api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('token'))

  const login = async (username, passwordHash) => {
    const response = await authApi.post('/login', { username, passwordHash })
    const jwt = typeof response.data === 'string' ? response.data : response.data?.token
    if (!jwt) throw new Error('The login response did not contain a JWT.')
    localStorage.setItem('token', jwt)
    setToken(jwt)
  }

  const logout = () => {
    localStorage.removeItem('token')
    setToken(null)
  }

  const value = useMemo(() => ({ token, isAuthenticated: Boolean(token), login, logout }), [token])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}
