import { useEffect, useState, type FormEvent } from 'react'
import './App.css'
import OrganisationManagement from './components/organisations/OrganisationManagement'
import OrganisationAdminManagement from './components/organisations/OrganisationAdminManagement'

type UserRole =
  | 'PLATFORM_ADMIN'
  | 'ADMIN'
  | 'SUPERVISOR'
  | 'INTERN'

type CurrentUser = {
  id: number
  organisationId: number | null
  fullName: string
  email: string
  role: UserRole
}

type DashboardPage =
  | 'overview'
  | 'organisations'
  | 'administrators'
  | 'internships'
  | 'settings'

const dashboardPages: {
  id: DashboardPage
  label: string
  icon: string
}[] = [
  { id: 'overview', label: 'Overview', icon: '▦' },
  { id: 'organisations', label: 'Organisations', icon: '▤' },
  { id: 'administrators', label: 'Administrators', icon: '♙' },
  { id: 'internships', label: 'Internships', icon: '◷' },
  { id: 'settings', label: 'Settings', icon: '⚙' },
]

type CsrfToken = {
  headerName: string
  parameterName: string
  token: string
}

async function getCsrfToken(): Promise<CsrfToken> {
  const response = await fetch('/api/csrf', {
    credentials: 'include',
    cache: 'no-store',
    headers: { Accept: 'application/json' },
  })

  if (!response.ok) {
    throw new Error('Unable to establish a secure connection. Please try again.')
  }

  return (await response.json()) as CsrfToken
}

function App() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [isLoading, setIsLoading] = useState(false)
  const [isSigningOut, setIsSigningOut] = useState(false)
  const [isCheckingSession, setIsCheckingSession] = useState(true)
  const [error, setError] = useState('')

  const [currentUser, setCurrentUser] =
    useState<CurrentUser | null>(null)

  const [activePage, setActivePage] =
    useState<DashboardPage>('overview')

  useEffect(() => {
    const controller = new AbortController()

    async function restoreSession() {
      try {
        const response = await fetch('/api/auth/me', {
          method: 'GET',
          credentials: 'include',
          cache: 'no-store',
          headers: { Accept: 'application/json' },
          signal: controller.signal,
        })

        if (response.ok) {
          const user = (await response.json()) as CurrentUser
          if (!controller.signal.aborted) setCurrentUser(user)
        } else if (response.status !== 401 && response.status !== 403) {
          if (!controller.signal.aborted) {
            setError('Unable to check your session. Please try signing in.')
          }
        }
      } catch {
        if (!controller.signal.aborted) {
          setError('Unable to connect to WorkTrail. Please try again.')
        }
      } finally {
        if (!controller.signal.aborted) setIsCheckingSession(false)
      }
    }

    void restoreSession()
    return () => controller.abort()
  }, [])

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (isLoading || isCheckingSession) return

    setError('')
    setIsLoading(true)

    try {
      const csrf = await getCsrfToken()
      const response = await fetch('/api/auth/login', {
        method: 'POST',
        credentials: 'include',
        cache: 'no-store',
        headers: {
          'Content-Type': 'application/json',
          Accept: 'application/json',
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify({ email: email.trim(), password }),
      })

      if (response.status === 401) {
        throw new Error('Invalid email or password.')
      }
      if (response.status === 403) {
        throw new Error('Sign-in was blocked. Please refresh and try again.')
      }
      if (!response.ok) {
        throw new Error('Unable to sign in right now. Please try again.')
      }

      const user = (await response.json()) as CurrentUser
      setCurrentUser(user)
      setActivePage('overview')
      setPassword('')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Something went wrong. Please try again.')
    } finally {
      setIsLoading(false)
    }
  }

  async function handleLogout() {
    if (isSigningOut) return
    setError('')
    setIsSigningOut(true)

    try {
      const csrf = await getCsrfToken()
      const response = await fetch('/api/auth/logout', {
        method: 'POST',
        credentials: 'include',
        cache: 'no-store',
        headers: { [csrf.headerName]: csrf.token },
      })

      if (!response.ok) {
        throw new Error('Unable to sign out. Please try again.')
      }

      setCurrentUser(null)
      setActivePage('overview')
      setEmail('')
      setPassword('')
      setShowPassword(false)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to sign out.')
    } finally {
      setIsSigningOut(false)
    }
  }

  if (isCheckingSession) {
    return (
      <div className="login-page">
        <div className="login-content" style={{ width: '100%' }}>
          <div className="login-card" role="status" aria-live="polite">
            <div className="mobile-logo">W</div>
            <div className="login-heading">
              <h2>WorkTrail</h2>
              <p>Checking your session...</p>
            </div>
          </div>
        </div>
      </div>
    )
  }

  // PLATFORM ADMINISTRATOR DASHBOARD

  if (
    currentUser &&
    currentUser.role === 'PLATFORM_ADMIN'
  ) {
    const pageTitles: Record<DashboardPage, string> = {
      overview: 'Dashboard overview',
      organisations: 'Organisations',
      administrators: 'Administrators',
      internships: 'Internships',
      settings: 'Settings',
    }

    return (
      <div className="admin-layout">
        <aside className="admin-sidebar">
          <div className="admin-sidebar-brand">
            <div className="brand-logo">W</div>
            <div>
              <h2>WorkTrail</h2>
              <p>Platform Administration</p>
            </div>
          </div>

          <div className="admin-sidebar-section">
            <span className="admin-sidebar-label">
              WORKSPACE
            </span>

            <nav
              className="admin-navigation"
              aria-label="Administrator navigation"
            >
              {dashboardPages.map((page) => (
                <button
                  key={page.id}
                  type="button"
                  className={
                    activePage === page.id
                      ? 'admin-nav-item active'
                      : 'admin-nav-item'
                  }
                  onClick={() => setActivePage(page.id)}
                >
                  <span aria-hidden="true">
                    {page.icon}
                  </span>
                  {page.label}
                </button>
              ))}
            </nav>
          </div>

          <div className="admin-sidebar-bottom">
            <div className="admin-user-info">
              <div className="admin-avatar">
                {currentUser.fullName
                  .charAt(0)
                  .toUpperCase()}
              </div>

              <div>
                <strong>{currentUser.fullName}</strong>
                <span>Platform Administrator</span>
              </div>
            </div>

            <button
              type="button"
              className="admin-signout"
              onClick={() => void handleLogout()}
                disabled={isSigningOut}
            >
              {isSigningOut ? 'Signing out...' : 'Sign out'}
            </button>
          </div>
        </aside>

        <main className="admin-main">
          {error && <p role="alert" style={{ color: '#dc2626', padding: '12px 24px' }}>{error}</p>}
          <header className="admin-topbar">
            <div>
              <span className="admin-breadcrumb">
                WorkTrail / Administration
              </span>
              <h1>{pageTitles[activePage]}</h1>
            </div>

            <div className="admin-topbar-account">
              <div className="admin-avatar">
                {currentUser.fullName
                  .charAt(0)
                  .toUpperCase()}
              </div>
              <span>{currentUser.fullName}</span>
            </div>
          </header>

          {activePage === 'overview' && (
            <div className="admin-page-content">
              <section className="admin-welcome">
                <span className="admin-eyebrow">
                  PLATFORM WORKSPACE
                </span>

                <h2>
                  Welcome back,{' '}
                  {currentUser.fullName.split(' ')[0]}.
                </h2>

                <p>
                  This is your WorkTrail administration
                  workspace. Manage organisations and
                  oversee workplace learning from one place.
                </p>
              </section>

              <div className="admin-stats">
                <div className="admin-stat-card">
                  <span>Organisations</span>
                  <strong>Coming soon</strong>
                  <p>
                    Organisation totals will be loaded
                    from the database.
                  </p>
                </div>

                <div className="admin-stat-card">
                  <span>Internships</span>
                  <strong>Coming soon</strong>
                  <p>
                    Internship activity will appear here.
                  </p>
                </div>

                <div className="admin-stat-card">
                  <span>Platform activity</span>
                  <strong>Coming soon</strong>
                  <p>
                    Administrative activity and updates.
                  </p>
                </div>
              </div>

              <section className="admin-section">
                <div className="admin-section-heading">
                  <h2>Platform management</h2>
                  <p>
                    Choose an area to manage.
                  </p>
                </div>

                <div className="admin-action-grid">
                  <button
                    type="button"
                    className="admin-action-card"
                    onClick={() =>
                      setActivePage('organisations')
                    }
                  >
                    <span className="admin-action-icon">
                      ▤
                    </span>
                    <strong>Organisations</strong>
                    <p>
                      View and manage companies registered
                      on WorkTrail.
                    </p>
                    <span className="admin-action-link">
                      Open organisations →
                    </span>
                  </button>

                  <button
                    type="button"
                    className="admin-action-card"
                    onClick={() =>
                      setActivePage('internships')
                    }
                  >
                    <span className="admin-action-icon">
                      ◷
                    </span>
                    <strong>Internships</strong>
                    <p>
                      Access the platform internship
                      management workspace.
                    </p>
                    <span className="admin-action-link">
                      Open internships →
                    </span>
                  </button>

                  <button
                    type="button"
                    className="admin-action-card"
                    onClick={() =>
                      setActivePage('settings')
                    }
                  >
                    <span className="admin-action-icon">
                      ⚙
                    </span>
                    <strong>Account settings</strong>
                    <p>
                      Review your administrator account
                      information.
                    </p>
                    <span className="admin-action-link">
                      Open settings →
                    </span>
                  </button>
                </div>
              </section>
            </div>
          )}

          {activePage === 'organisations' && (
            <OrganisationManagement />
          )}

          {activePage === 'administrators' && (
            <OrganisationAdminManagement />
          )}

          {activePage === 'internships' && (
            <div className="admin-page-content">
              <section className="admin-placeholder">
                <div className="admin-placeholder-icon">
                  ◷
                </div>

                <h2>Internship management</h2>

                <p>
                  This section will provide access to
                  internship records and platform-level
                  oversight once we connect the relevant
                  backend functionality.
                </p>

                <button
                  type="button"
                  className="admin-primary-button"
                  onClick={() =>
                    setActivePage('overview')
                  }
                >
                  Back to overview
                </button>
              </section>
            </div>
          )}

          {activePage === 'settings' && (
            <div className="admin-page-content">
              <section className="admin-section">
                <div className="admin-section-heading">
                  <h2>Account information</h2>
                  <p>
                    Your current WorkTrail account details.
                  </p>
                </div>

                <div className="admin-account-card">
                  <div>
                    <span>Full name</span>
                    <strong>{currentUser.fullName}</strong>
                  </div>

                  <div>
                    <span>Email address</span>
                    <strong>{currentUser.email}</strong>
                  </div>

                  <div>
                    <span>Account role</span>
                    <strong>
                      {currentUser.role.replaceAll('_', ' ')}
                    </strong>
                  </div>
                </div>
              </section>
            </div>
          )}
        </main>
      </div>
    )
  }

  // OTHER AUTHENTICATED ROLES

  if (currentUser) {
    return (
      <div className="login-page">
        <div className="login-brand">
          <div className="brand-logo">W</div>
          <h1>WorkTrail</h1>

          <p className="brand-description">
            Every hour counts. Every milestone matters.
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
            © {new Date().getFullYear()} WorkTrail.
            All rights reserved.
          </p>
        </div>

        <div className="login-content">
          <div className="login-card">
            <div className="mobile-logo">W</div>

            <div className="login-heading">
              <h2>
                Welcome, {currentUser.fullName}
              </h2>
              <p>You're signed in to WorkTrail.</p>
            </div>

            {error && <p role="alert" style={{ color: '#dc2626' }}>{error}</p>}
            <div className="form-group">
              <label>Full name</label>
              <p>{currentUser.fullName}</p>
            </div>

            <div className="form-group">
              <label>Email address</label>
              <p>{currentUser.email}</p>
            </div>

            <div className="form-group">
              <label>Account role</label>
              <p>
                {currentUser.role.replaceAll('_', ' ')}
              </p>
            </div>

            <button
              type="button"
              className="login-button"
              onClick={() => void handleLogout()}
                disabled={isSigningOut}
            >
              {isSigningOut ? 'Signing out...' : 'Sign out'}
            </button>
          </div>
        </div>
      </div>
    )
  }

  // LOGIN SCREEN

  return (
    <div className="login-page">
      <div className="login-brand">
        <div className="brand-logo">W</div>

        <h1>WorkTrail</h1>

        <p className="brand-description">
          Every hour counts. Every milestone matters.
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
          © {new Date().getFullYear()} WorkTrail.
          All rights reserved.
        </p>
      </div>

      <div className="login-content">
        <div className="login-card">
          <div className="mobile-logo">W</div>

          <div className="login-heading">
            <h2>Welcome back</h2>

            <p>
              Sign in to your WorkTrail account
              to continue.
            </p>
          </div>

          <form onSubmit={handleSubmit}>
            <div className="form-group">
              <label htmlFor="email">
                Email address
              </label>

              <input
                id="email"
                type="email"
                placeholder="you@company.co.za"
                value={email}
                onChange={(event) =>
                  setEmail(event.target.value)
                }
                autoComplete="email"
                required
                disabled={isLoading}
              />
            </div>

            <div className="form-group">
              <label htmlFor="password">
                Password
              </label>

              <div className="password-wrapper">
                <input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  placeholder="Enter your password"
                  value={password}
                  onChange={(event) =>
                    setPassword(event.target.value)
                  }
                  autoComplete="current-password"
                  required
                  disabled={isLoading}
                />

                <button
                  type="button"
                  className="password-toggle"
                  onClick={() =>
                    setShowPassword(!showPassword)
                  }
                  disabled={isLoading}
                  aria-label={
                    showPassword
                      ? 'Hide password'
                      : 'Show password'
                  }
                >
                  {showPassword ? 'Hide' : 'Show'}
                </button>
              </div>
            </div>

            {error && (
              <p
                role="alert"
                style={{
                  color: '#dc2626',
                  fontSize: '14px',
                  marginBottom: '16px',
                  lineHeight: 1.5,
                }}
              >
                {error}
              </p>
            )}

            <button
              type="submit"
              className="login-button"
              disabled={isLoading}
            >
              {isLoading
                ? 'Signing in...'
                : 'Sign in to WorkTrail'}
            </button>
          </form>

          <div className="login-help">
            <p>
              New to WorkTrail?
              <br />
              Contact your organisation administrator
              to request access.
            </p>
          </div>
        </div>
      </div>
    </div>
  )
}

export default App
