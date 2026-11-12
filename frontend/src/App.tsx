
import { useState } from 'react'
import './App.css'

function App() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)

  function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()

    // Backend authentication will be connected next.
    alert('Login functionality is coming next!')
  }

  return (
    <div className="login-page">
      <div className="login-brand">
        <div className="brand-logo">K</div>

        <h1>Kgosix Learn</h1>

        <p className="brand-description">
          Your internship journey, organised.
        </p>

        <div className="brand-features">
          <div className="feature">
            <span className="feature-icon">✓</span>
            <span>Track your internship hours</span>
          </div>

          <div className="feature">
            <span className="feature-icon">✓</span>
            <span>Manage digital logbooks</span>
          </div>

          <div className="feature">
            <span className="feature-icon">✓</span>
            <span>Monitor your progress</span>
          </div>
        </div>

        <p className="brand-footer">
          © {new Date().getFullYear()} Kgosix Learn
        </p>
      </div>

      <div className="login-content">
        <div className="login-card">
          <div className="mobile-logo">K</div>

          <div className="login-heading">
            <h2>Welcome back</h2>
            <p>Sign in to continue your internship journey.</p>
          </div>

          <form onSubmit={handleSubmit}>
            <div className="form-group">
              <label htmlFor="email">Email address</label>

              <input
                id="email"
                type="email"
                placeholder="you@example.com"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                autoComplete="email"
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="password">Password</label>

              <div className="password-wrapper">
                <input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  placeholder="Enter your password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  autoComplete="current-password"
                  required
                />

                <button
                  type="button"
                  className="password-toggle"
                  onClick={() => setShowPassword(!showPassword)}
                >
                  {showPassword ? 'Hide' : 'Show'}
                </button>
              </div>
            </div>

            <button type="submit" className="login-button">
              Sign in
            </button>
          </form>

          <div className="login-help">
            <p>
              Need access to Kgosix Learn?
              <br />
              Contact your organisation administrator.
            </p>
          </div>
        </div>
      </div>
    </div>
  )
}

export default App
