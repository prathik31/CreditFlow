import { useState } from 'react'
import { Navigate } from 'react-router-dom'
import { Eye, EyeOff, ShieldCheck } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { getApiError } from '../services/api'

export default function Login() {
  const [username, setUsername] = useState('')
  const [passwordHash, setPasswordHash] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const { login, isAuthenticated } = useAuth()

  const handleSubmit = async (event) => {
    event.preventDefault()
    setError('')
    if (!username.trim() || !passwordHash) {
      setError('Enter both username and password.')
      return
    }
    setLoading(true)
    try {
      await login(username.trim(), passwordHash)
    } catch (requestError) {
      setError(getApiError(requestError, 'Login failed. Check your credentials.'))
    } finally {
      setLoading(false)
    }
  }

  if (isAuthenticated) return <Navigate to="/dashboard" replace />

  return (
    <main className="login-page">
      <section className="login-brand">
        <div className="login-brand-content">
          <div className="brand-logo-large">C</div>
          <h1>CreditFlow</h1>
          <p>Wholesale credit management, built for clear and confident decisions.</p>
          <div className="brand-feature"><ShieldCheck size={22} /><span>Secure administrator access</span></div>
        </div>
      </section>
      <section className="login-form-section">
        <form className="login-card" onSubmit={handleSubmit}>
          <div className="login-heading"><span>Welcome back</span><h2>Sign in to your account</h2></div>
          {error && <div className="alert error">{error}</div>}
          <label>Username<input value={username} onChange={(event) => setUsername(event.target.value)} placeholder="Enter your username" autoComplete="username" /></label>
          <label>Password
            <div className="password-input">
              <input type={showPassword ? 'text' : 'password'} value={passwordHash} onChange={(event) => setPasswordHash(event.target.value)} placeholder="Enter your password" autoComplete="current-password" />
              <button type="button" onClick={() => setShowPassword((visible) => !visible)}>{showPassword ? <EyeOff size={18} /> : <Eye size={18} />}</button>
            </div>
          </label>
          <button className="primary-button login-button" disabled={loading}>{loading ? 'Signing in...' : 'Sign In'}</button>
        </form>
      </section>
    </main>
  )
}
