import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import './App.css'
import './WorkTrailLayout.css'

import AcceptInvitation from './components/registration/AcceptInvitation'
import BusinessRegistration from './components/registration/BusinessRegistration'
import BusinessEmailVerification from './components/registration/BusinessEmailVerification'
import BusinessAccountActivation from './components/registration/BusinessAccountActivation'
import BusinessEmailResend from './components/registration/BusinessEmailResend'
import BusinessRegistrationManagement from './components/registration/BusinessRegistrationManagement'
import TermsAndConditions from './components/legal/TermsAndConditions'
import PrivacyPolicy from './components/legal/PrivacyPolicy'

import OrganisationManagement from './components/organisations/OrganisationManagement'
import OrganisationAdminManagement from './components/organisations/OrganisationAdminManagement'
import OrganisationUserManagement from './components/organisations/OrganisationUserManagement'
import InternshipProgressDashboard from './components/internships/InternshipProgressDashboard'
import InternshipManagement from './components/internships/InternshipManagement'
import PlatformInternshipManagement from './components/internships/PlatformInternshipManagement'
import InternDigitalLogbook from './components/logbook/InternDigitalLogbook'
import SupervisorApprovalDashboard from './components/supervisors/SupervisorApprovalDashboard'
import HrVerificationDashboard from './components/hr/HrVerificationDashboard'
import StipendManagement from './components/stipends/StipendManagement'
import NotificationBell from './components/notifications/NotificationBell'
import WorkTrailDatePicker from './components/ui/WorkTrailDatePicker'

type UserRole =
  | 'PLATFORM_ADMIN'
  | 'ADMIN'
  | 'HR'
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
  | 'business-applications'
  | 'internships'
  | 'settings'

type InternPage = 'overview' | 'logbook' | 'reports'

type OrganisationPage =
  | 'progress'
  | 'management'
  | 'users'
  | 'register'
  | 'settings'
  | 'stipends'

type CsrfToken = {
  headerName: string
  parameterName: string
  token: string
}

type AssignableUser = {
  id: number
  fullName: string
  role: UserRole
}

type PlatformDashboardStats = {
  organisationCount: number
  userCount: number
  internshipCount: number
  activeInternshipCount: number
  pendingBusinessApplicationCount: number
}

const dashboardPages: {
  id: DashboardPage
  label: string
  icon: string
}[] = [
  { id: 'overview', label: 'Overview', icon: '▦' },
  { id: 'organisations', label: 'Organisations', icon: '▤' },
  { id: 'administrators', label: 'Administrators', icon: '♙' },
  { id: 'business-applications', label: 'Business applications', icon: '▤' },
  { id: 'internships', label: 'Internships', icon: '◷' },
  { id: 'settings', label: 'Settings', icon: '⚙' },
]

const internPages: {
  id: InternPage
  label: string
  icon: string
}[] = [
  { id: 'overview', label: 'Overview', icon: '▦' },
  { id: 'logbook', label: 'My logbook', icon: '▤' },
  { id: 'reports', label: 'Reports', icon: '▥' },
]

const organisationPages: {
  id: OrganisationPage
  label: string
  icon: string
}[] = [
  { id: 'progress', label: 'Internship progress', icon: '▦' },
  { id: 'management', label: 'Manage internships', icon: '▤' },
  { id: 'users', label: 'Manage users', icon: '♙' },
  { id: 'register', label: 'Register internship', icon: '◷' },
  { id: 'stipends', label: 'Stipends', icon: 'R' },
  { id: 'settings', label: 'Account settings', icon: '⚙' },
]

async function getCsrfToken(): Promise<CsrfToken> {
  const response = await fetch('/api/csrf', {
    credentials: 'include',
    cache: 'no-store',
    headers: { Accept: 'application/json' },
  })

  if (!response.ok) {
    throw new Error(
      'Unable to establish a secure connection. Please try again.',
    )
  }

  return (await response.json()) as CsrfToken
}

function RegisterInternship({
  organisationId,
  onCreated,
}: {
  organisationId: number | null
  onCreated: () => void
}) {
  const [users, setUsers] = useState<AssignableUser[]>([])
  const [loadingUsers, setLoadingUsers] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [submitError, setSubmitError] = useState('')
  const [success, setSuccess] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const [title, setTitle] = useState('')
  const [internId, setInternId] = useState('')
  const [supervisorId, setSupervisorId] = useState('')
  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')
  const [requiredHours, setRequiredHours] = useState('')

  useEffect(() => {
    const controller = new AbortController()

    async function loadUsers() {
      try {
        const response = await fetch(
          '/api/organisation/users/assignable',
          {
            credentials: 'include',
            cache: 'no-store',
            headers: { Accept: 'application/json' },
            signal: controller.signal,
          },
        )

        if (!response.ok) {
          throw new Error('Unable to load eligible users.')
        }

        const data =
          (await response.json()) as AssignableUser[]

        if (!controller.signal.aborted) {
          setUsers(data)
        }
      } catch {
        if (!controller.signal.aborted) {
          setLoadError(
            'Unable to load eligible interns and supervisors. Please refresh and try again.',
          )
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoadingUsers(false)
        }
      }
    }

    void loadUsers()

    return () => controller.abort()
  }, [])

  const interns = users.filter(
    (user) => user.role === 'INTERN',
  )

  const supervisors = users.filter(
    (user) => user.role === 'SUPERVISOR',
  )

  async function handleRegister(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()

    if (submitting) return

    setSubmitError('')
    setSuccess('')

    if (organisationId == null) {
      setSubmitError(
        'Your administrator account is not assigned to an organisation.',
      )
      return
    }

    if (
      !title.trim() ||
      !internId ||
      !supervisorId ||
      !startDate
    ) {
      setSubmitError('Complete all required fields.')
      return
    }

    if (endDate && endDate < startDate) {
      setSubmitError(
        'The end date cannot be before the start date.',
      )
      return
    }

    const hours = requiredHours.trim()
      ? Number(requiredHours)
      : null

    if (
      hours !== null &&
      (
        !Number.isFinite(hours) ||
        hours <= 0 ||
        hours > 99999999.99 ||
        !/^\d+(\.\d{1,2})?$/.test(requiredHours.trim())
      )
    ) {
      setSubmitError(
        'Required hours must be greater than zero, with at most two decimal places.',
      )
      return
    }

    setSubmitting(true)

    try {
      const csrf = await getCsrfToken()

      const response = await fetch('/api/internships', {
        method: 'POST',
        credentials: 'include',
        cache: 'no-store',
        headers: {
          'Content-Type': 'application/json',
          Accept: 'application/json',
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify({
          organisationId,
          internId: Number(internId),
          supervisorId: Number(supervisorId),
          title: title.trim(),
          startDate,
          endDate: endDate || null,
          requiredHours: hours,
        }),
      })

      if (!response.ok) {
        if (
          response.status === 401 ||
          response.status === 403
        ) {
          throw new Error(
            'Your session or permissions do not allow this action. Please sign in again.',
          )
        }

        throw new Error(
          'Internship registration failed. Check the details and try again.',
        )
      }

      setSuccess('Internship registered successfully.')

      setTitle('')
      setInternId('')
      setSupervisorId('')
      setStartDate('')
      setEndDate('')
      setRequiredHours('')

      onCreated()
    } catch (err) {
      setSubmitError(
        err instanceof Error
          ? err.message
          : 'Unable to register internship.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section className="admin-section" style={{ marginBottom: 24 }}>
      <div className="admin-section-heading">
        <h2>Register internship</h2>
        <p>
          Assign an intern and supervisor from your organisation.
        </p>
      </div>

      {loadingUsers && (
        <p role="status">Loading eligible users...</p>
      )}

      {loadError && (
        <p role="alert" style={{ color: '#dc2626' }}>
          {loadError}
        </p>
      )}

      {!loadingUsers &&
        !loadError &&
        (interns.length === 0 ||
          supervisors.length === 0) && (
          <p role="status">
            You need at least one active intern and one
            active supervisor before registering an internship.
          </p>
        )}

      <form
        onSubmit={(event) => void handleRegister(event)}
        style={{
          display: 'grid',
          gap: 16,
          maxWidth: 640,
        }}
      >
        <div className="form-group">
          <label htmlFor="internship-title">
            Internship title
          </label>
          <input
            id="internship-title"
            type="text"
            value={title}
            maxLength={150}
            required
            disabled={submitting}
            placeholder="e.g. Software Development Internship"
            onChange={(event) =>
              setTitle(event.target.value)
            }
          />
        </div>

        <div className="form-group">
          <label htmlFor="internship-intern">
            Intern
          </label>
          <select
            id="internship-intern"
            value={internId}
            required
            disabled={
              loadingUsers ||
              !!loadError ||
              submitting
            }
            onChange={(event) =>
              setInternId(event.target.value)
            }
          >
            <option value="">Select an intern</option>
            {interns.map((user) => (
              <option key={user.id} value={user.id}>
                {user.fullName}
              </option>
            ))}
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="internship-supervisor">
            Supervisor
          </label>
          <select
            id="internship-supervisor"
            value={supervisorId}
            required
            disabled={
              loadingUsers ||
              !!loadError ||
              submitting
            }
            onChange={(event) =>
              setSupervisorId(event.target.value)
            }
          >
            <option value="">Select a supervisor</option>
            {supervisors.map((user) => (
              <option key={user.id} value={user.id}>
                {user.fullName}
              </option>
            ))}
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="internship-start">
            Start date
          </label>
          <WorkTrailDatePicker
            id="internship-start"
            value={startDate}
            onChange={setStartDate}
            disabled={submitting}
            ariaLabel="Internship start date"
          />
        </div>

        <div className="form-group">
          <label htmlFor="internship-end">
            End date (optional)
          </label>
          <WorkTrailDatePicker
            id="internship-end"
            value={endDate}
            onChange={setEndDate}
            min={startDate || undefined}
            disabled={submitting}
            placeholder="Choose an end date"
            ariaLabel="Internship end date"
          />
        </div>

        <div className="form-group">
          <label htmlFor="internship-hours">
            Required hours (optional)
          </label>
          <input
            id="internship-hours"
            type="number"
            min="0.01"
            max="99999999.99"
            step="0.01"
            value={requiredHours}
            disabled={submitting}
            placeholder="e.g. 480"
            onChange={(event) =>
              setRequiredHours(event.target.value)
            }
          />
        </div>

        {submitError && (
          <p role="alert" style={{ color: '#dc2626' }}>
            {submitError}
          </p>
        )}

        {success && (
          <p role="status" style={{ color: '#15803d' }}>
            {success}
          </p>
        )}

        <button
          type="submit"
          className="admin-primary-button"
          disabled={
            submitting ||
            loadingUsers ||
            !!loadError ||
            interns.length === 0 ||
            supervisors.length === 0 ||
            organisationId == null
          }
        >
          {submitting
            ? 'Registering...'
            : 'Register internship'}
        </button>
      </form>
    </section>
  )
}

function App() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [forgotPasswordOpen, setForgotPasswordOpen] = useState(false)
  const [resetEmail, setResetEmail] = useState('')
  const [resetLoading, setResetLoading] = useState(false)
  const [resetMessage, setResetMessage] = useState('')
  const [resetError, setResetError] = useState('')

  const [isLoading, setIsLoading] = useState(false)
  const [isSigningOut, setIsSigningOut] = useState(false)
  const [isCheckingSession, setIsCheckingSession] =
    useState(true)

  const [error, setError] = useState('')

  const [currentUser, setCurrentUser] =
    useState<CurrentUser | null>(null)

  const [activePage, setActivePage] =
    useState<DashboardPage>('overview')

  const [internPage, setInternPage] =
    useState<InternPage>('overview')

  const [organisationPage, setOrganisationPage] =
    useState<OrganisationPage>('progress')

  const [internshipRefreshKey, setInternshipRefreshKey] =
    useState(0)

  const [userRefreshKey, setUserRefreshKey] =
    useState(0)

  const [platformStats, setPlatformStats] =
    useState<PlatformDashboardStats | null>(null)
  const [platformStatsLoading, setPlatformStatsLoading] =
    useState(false)
  const [platformStatsError, setPlatformStatsError] =
    useState('')

  useEffect(() => {
    const controller = new AbortController()

    async function restoreSession() {
      try {
        const response = await fetch('/api/auth/me', {
          method: 'GET',
          credentials: 'include',
          cache: 'no-store',
          headers: {
            Accept: 'application/json',
          },
          signal: controller.signal,
        })

        if (response.ok) {
          const user =
            (await response.json()) as CurrentUser

          if (!controller.signal.aborted) {
            setCurrentUser(user)
          }
        } else if (
          response.status !== 401 &&
          response.status !== 403
        ) {
          if (!controller.signal.aborted) {
            setError(
              'Unable to check your session. Please try signing in.',
            )
          }
        }
      } catch {
        if (!controller.signal.aborted) {
          setError(
            'Unable to connect to WorkTrail. Please try again.',
          )
        }
      } finally {
        if (!controller.signal.aborted) {
          setIsCheckingSession(false)
        }
      }
    }

    void restoreSession()

    return () => controller.abort()
  }, [])

  useEffect(() => {
    if (currentUser?.role !== 'PLATFORM_ADMIN') {
      setPlatformStats(null)
      setPlatformStatsLoading(false)
      setPlatformStatsError('')
      return
    }

    const controller = new AbortController()

    async function loadPlatformDashboard() {
      setPlatformStatsLoading(true)
      setPlatformStatsError('')

      try {
        const response = await fetch('/api/platform/dashboard', {
          method: 'GET',
          credentials: 'include',
          cache: 'no-store',
          headers: { Accept: 'application/json' },
          signal: controller.signal,
        })

        if (!response.ok) {
          throw new Error('Unable to load platform statistics.')
        }

        const stats =
          (await response.json()) as PlatformDashboardStats

        if (!controller.signal.aborted) {
          setPlatformStats(stats)
        }
      } catch {
        if (!controller.signal.aborted) {
          setPlatformStatsError(
            'Platform statistics could not be loaded. Please refresh the page.',
          )
        }
      } finally {
        if (!controller.signal.aborted) {
          setPlatformStatsLoading(false)
        }
      }
    }

    void loadPlatformDashboard()

    return () => controller.abort()
  }, [currentUser?.role])

  async function handleSubmit(
    event: FormEvent<HTMLFormElement>,
  ) {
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
        body: JSON.stringify({
          email: email.trim(),
          password,
        }),
      })

      if (response.status === 401) {
        throw new Error('Invalid email or password.')
      }

      if (response.status === 403) {
        throw new Error(
          'Sign-in was blocked. Please refresh and try again.',
        )
      }

      if (!response.ok) {
        throw new Error(
          'Unable to sign in right now. Please try again.',
        )
      }

      const user =
        (await response.json()) as CurrentUser

      setCurrentUser(user)
      setActivePage('overview')
      setInternPage('overview')
      setOrganisationPage('progress')
      setPassword('')
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Something went wrong. Please try again.',
      )
    } finally {
      setIsLoading(false)
    }
  }

  async function handleForgotPassword(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (resetLoading) return

    setResetError('')
    setResetMessage('')
    setResetLoading(true)

    try {
      const csrf = await getCsrfToken()
      const response = await fetch('/api/auth/forgot-password', {
        method: 'POST',
        credentials: 'include',
        cache: 'no-store',
        headers: {
          'Content-Type': 'application/json',
          Accept: 'application/json',
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify({ email: resetEmail.trim() }),
      })

      if (!response.ok) {
        throw new Error(
          'Password recovery is not available yet. Please contact your organisation administrator.',
        )
      }

      setResetMessage(
        'If an account exists for that email address, you will receive password-reset instructions shortly.',
      )
    } catch (err) {
      setResetError(
        err instanceof Error ? err.message : 'Unable to request a password reset.',
      )
    } finally {
      setResetLoading(false)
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
        headers: {
          [csrf.headerName]: csrf.token,
        },
      })

      if (!response.ok) {
        throw new Error(
          'Unable to sign out. Please try again.',
        )
      }

      setCurrentUser(null)
      setActivePage('overview')
      setInternPage('overview')
      setOrganisationPage('progress')
      setEmail('')
      setPassword('')
      setShowPassword(false)
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to sign out.',
      )
    } finally {
      setIsSigningOut(false)
    }
  }

  function renderSidebar(
    user: CurrentUser,
    navigation: ReactNode,
    roleLabel: string,
  ) {
    return (
      <aside className="admin-sidebar wt-sidebar">
        <div className="admin-sidebar-brand">
          <div className="brand-logo">▤</div>
          <div>
            <h2>
              worktrail
              <span className="wt-brand-dot">.</span>
            </h2>
            <p>{roleLabel}</p>
          </div>
        </div>

        <div className="admin-sidebar-section">
          <span className="admin-sidebar-label">
            YOUR WORKSPACE
          </span>

          <nav
            className="admin-navigation"
            aria-label={`${roleLabel} navigation`}
          >
            {navigation}
          </nav>
        </div>

        <div className="admin-sidebar-bottom">
          <div className="wt-sidebar-note">
            <span>ONE DAY AT A TIME</span>
            <strong>Small entries. Real progress.</strong>
          </div>

          <div className="admin-user-info">
            <div className="admin-avatar">
              {user.fullName.charAt(0).toUpperCase()}
            </div>

            <div>
              <strong>{user.fullName}</strong>
              <span>{roleLabel}</span>
            </div>
          </div>

          <button
            type="button"
            className="admin-signout"
            onClick={() => void handleLogout()}
            disabled={isSigningOut}
          >
            {isSigningOut
              ? 'Signing out...'
              : 'Sign out'}
          </button>
        </div>
      </aside>
    )
  }

  function renderTopbar(
    user: CurrentUser,
    pageTitle: string,
  ) {
    return (
      <header className="admin-topbar wt-topbar">
        <div>
          <span className="admin-breadcrumb">
            Workspace / {pageTitle}
          </span>
          <h1>{pageTitle}</h1>
        </div>

        <div className="admin-topbar-account">
          <span className="wt-topbar-status">
            <i /> Built for your next chapter
          </span>

          <NotificationBell
            key={user.id}
            userId={user.id}
            onOpenLogbookEntry={() => {
              if (user.role === 'INTERN') {
                setInternPage('logbook')
              }
            }}
          />

          <div className="admin-avatar">
            {user.fullName.charAt(0).toUpperCase()}
          </div>
        </div>
      </header>
    )
  }

  function renderAccountSettings(user: CurrentUser) {
    return (
      <div className="admin-page-content wt-content">
        <section className="admin-section">
          <div className="admin-section-heading">
            <h2>Account information</h2>
            <p>Your current WorkTrail account details.</p>
          </div>

          <div className="admin-account-card">
            <div>
              <span>Full name</span>
              <strong>{user.fullName}</strong>
            </div>

            <div>
              <span>Email address</span>
              <strong>{user.email}</strong>
            </div>

            <div>
              <span>Account role</span>
              <strong>
                {user.role.replaceAll('_', ' ')}
              </strong>
            </div>
          </div>
        </section>
      </div>
    )
  }

  if (isCheckingSession) {
    return (
      <div className="login-page">
        <div
          className="login-content"
          style={{ width: '100%' }}
        >
          <div
            className="login-card"
            role="status"
            aria-live="polite"
          >
            <div className="mobile-logo">▤</div>
            <div className="login-heading">
              <h2>
                worktrail
                <span className="wt-brand-dot">.</span>
              </h2>
              <p>Checking your session...</p>
            </div>
          </div>
        </div>
      </div>
    )
  }

  if (currentUser?.role === 'PLATFORM_ADMIN') {
    const pageTitles: Record<DashboardPage, string> = {
      overview: 'Dashboard overview',
      organisations: 'Organisations',
      administrators: 'Administrators',
      'business-applications': 'Business applications',
      internships: 'Internships',
      settings: 'Settings',
    }

    return (
      <div className="admin-layout wt-app-shell">
        {renderSidebar(
          currentUser,
          dashboardPages.map((page) => (
            <button
              key={page.id}
              type="button"
              className={
                activePage === page.id
                  ? 'admin-nav-item active'
                  : 'admin-nav-item'
              }
              aria-current={
                activePage === page.id
                  ? 'page'
                  : undefined
              }
              onClick={() => setActivePage(page.id)}
            >
              <span aria-hidden="true">
                {page.icon}
              </span>
              {page.label}
            </button>
          )),
          'Platform Administrator',
        )}

        <main className="admin-main wt-main">
          {renderTopbar(
            currentUser,
            pageTitles[activePage],
          )}

          {error && (
            <p role="alert" style={{ color: '#dc2626' }}>
              {error}
            </p>
          )}

          {activePage === 'overview' && (
            <div className="admin-page-content wt-content">
              <section className="admin-welcome">
                <span className="admin-eyebrow">
                  PLATFORM WORKSPACE
                </span>

                <h2>
                  Welcome back,{' '}
                  {currentUser.fullName.split(' ')[0]}.
                </h2>

                <p>
                  Manage organisations and oversee
                  workplace learning from one place.
                </p>
              </section>

              <div className="admin-stats" aria-live="polite">
                <div className="admin-stat-card">
                  <span>Organisations</span>
                  <strong>
                    {platformStatsLoading
                      ? '…'
                      : platformStats?.organisationCount ?? '—'}
                  </strong>
                  <p>Registered organisations</p>
                </div>

                <div className="admin-stat-card">
                  <span>Internships</span>
                  <strong>
                    {platformStatsLoading
                      ? '…'
                      : platformStats?.internshipCount ?? '—'}
                  </strong>
                  <p>Total internship records</p>
                </div>

                <div className="admin-stat-card">
                  <span>Active internships</span>
                  <strong>
                    {platformStatsLoading
                      ? '…'
                      : platformStats?.activeInternshipCount ?? '—'}
                  </strong>
                  <p>Currently marked active</p>
                </div>

                <div className="admin-stat-card">
                  <span>Registered users</span>
                  <strong>
                    {platformStatsLoading
                      ? '…'
                      : platformStats?.userCount ?? '—'}
                  </strong>
                  <p>All user accounts</p>
                </div>

                <div className="admin-stat-card">
                  <span>Pending applications</span>
                  <strong>
                    {platformStatsLoading
                      ? '…'
                      : platformStats?.pendingBusinessApplicationCount ?? '—'}
                  </strong>
                  <p>Awaiting verification or review</p>
                </div>
              </div>

              {platformStatsError && (
                <p role="alert" className="admin-dashboard-error">
                  {platformStatsError}
                </p>
              )}

              <section className="admin-section">
                <div className="admin-section-heading">
                  <h2>Platform management</h2>
                  <p>Choose an area to manage.</p>
                </div>

                <div className="admin-action-grid">
                  {[
                    {
                      id: 'organisations' as DashboardPage,
                      title: 'Organisations',
                      description:
                        'View and manage companies registered on WorkTrail.',
                    },
                    {
                      id: 'internships' as DashboardPage,
                      title: 'Internships',
                      description:
                        'Access the internship management workspace.',
                    },
                    {
                      id: 'settings' as DashboardPage,
                      title: 'Account settings',
                      description:
                        'Review your account information.',
                    },
                  ].map((action) => (
                    <button
                      key={action.id}
                      type="button"
                      className="admin-action-card"
                      onClick={() =>
                        setActivePage(action.id)
                      }
                    >
                      <strong>{action.title}</strong>
                      <p>{action.description}</p>
                      <span className="admin-action-link">
                        Open →
                      </span>
                    </button>
                  ))}
                </div>
              </section>
            </div>
          )}

          {activePage === 'organisations' && (
            <OrganisationManagement />
          )}

          {activePage === 'business-applications' && (
            <BusinessRegistrationManagement />
          )}

          {activePage === 'administrators' && (
            <OrganisationAdminManagement />
          )}

          {activePage === 'internships' && (
            <div className="admin-page-content wt-content">
              <PlatformInternshipManagement />
            </div>
          )}

          {activePage === 'settings' &&
            renderAccountSettings(currentUser)}
        </main>
      </div>
    )
  }

  if (currentUser?.role === 'ADMIN') {
    const organisationPageTitles: Record<
      OrganisationPage,
      string
    > = {
      progress: 'Internship progress',
      management: 'Manage internships',
      users: 'Manage users',
      register: 'Register internship',
      stipends: 'Stipend management',
      settings: 'Account settings',
    }

    return (
      <div className="admin-layout wt-app-shell">
        {renderSidebar(
          currentUser,
          organisationPages.map((page) => (
            <button
              key={page.id}
              type="button"
              className={
                organisationPage === page.id
                  ? 'admin-nav-item active'
                  : 'admin-nav-item'
              }
              aria-current={
                organisationPage === page.id
                  ? 'page'
                  : undefined
              }
              onClick={() =>
                setOrganisationPage(page.id)
              }
            >
              <span aria-hidden="true">
                {page.icon}
              </span>
              {page.label}
            </button>
          )),
          'Organisation Administrator',
        )}

        <main className="admin-main wt-main">
          {renderTopbar(
            currentUser,
            organisationPageTitles[organisationPage],
          )}

          {error && (
            <p role="alert" style={{ color: '#dc2626' }}>
              {error}
            </p>
          )}

          {organisationPage === 'progress' && (
            <div className="admin-page-content wt-content">
              <InternshipProgressDashboard
                key={internshipRefreshKey}
              />
            </div>
          )}

          {organisationPage === 'management' && (
            <div className="admin-page-content wt-content">
              <InternshipManagement
                key={internshipRefreshKey}
              />
            </div>
          )}

          {organisationPage === 'users' && (
            <div className="admin-page-content wt-content">
              <OrganisationUserManagement
                onUserCreated={() =>
                  setUserRefreshKey(
                    (value) => value + 1,
                  )
                }
              />
            </div>
          )}

          {organisationPage === 'register' && (
            <div className="admin-page-content wt-content">
              <RegisterInternship
                key={userRefreshKey}
                organisationId={
                  currentUser.organisationId
                }
                onCreated={() =>
                  setInternshipRefreshKey(
                    (value) => value + 1,
                  )
                }
              />
            </div>
          )}

          {organisationPage === 'stipends' && (
            <div className="admin-page-content wt-content">
              <StipendManagement />
            </div>
          )}

          {organisationPage === 'settings' &&
            renderAccountSettings(currentUser)}
        </main>
      </div>
    )
  }

  if (currentUser?.role === 'HR') {
    return (
      <div className="admin-layout wt-app-shell">
        {renderSidebar(
          currentUser,
          <div className="admin-nav-item active" aria-current="page">
            <span aria-hidden="true">✓</span>
            HR verification
          </div>,
          'HR Reviewer',
        )}
        <main className="admin-main wt-main">
          {renderTopbar(currentUser, 'HR verification')}
          {error && <p role="alert" style={{ color: '#dc2626' }}>{error}</p>}
          <div className="admin-page-content wt-content">
            <HrVerificationDashboard />
          </div>
        </main>
      </div>
    )
  }

  if (currentUser?.role === 'SUPERVISOR') {
    return (
      <div className="admin-layout wt-app-shell">
        {renderSidebar(
          currentUser,
          <div
            className="admin-nav-item active"
            aria-current="page"
          >
            <span aria-hidden="true">✓</span>
            Logbook approvals
          </div>,
          'Supervisor',
        )}

        <main className="admin-main wt-main">
          {renderTopbar(
            currentUser,
            'Logbook approvals',
          )}

          {error && (
            <p role="alert" style={{ color: '#dc2626' }}>
              {error}
            </p>
          )}

          <div className="admin-page-content wt-content">
            <SupervisorApprovalDashboard />
          </div>
        </main>
      </div>
    )
  }

  if (currentUser?.role === 'INTERN') {
    const internPageTitles: Record<InternPage, string> = {
      overview: 'Overview',
      logbook: 'My logbook',
      reports: 'Reports',
    }

    return (
      <div className="admin-layout wt-app-shell">
        {renderSidebar(
          currentUser,
          internPages.map((page) => (
            <button
              key={page.id}
              type="button"
              className={
                internPage === page.id
                  ? 'admin-nav-item active'
                  : 'admin-nav-item'
              }
              aria-current={
                internPage === page.id
                  ? 'page'
                  : undefined
              }
              onClick={() => setInternPage(page.id)}
            >
              <span aria-hidden="true">
                {page.icon}
              </span>
              {page.label}
            </button>
          )),
          'Intern Workspace',
        )}

        <main className="admin-main wt-main">
          {renderTopbar(
            currentUser,
            internPageTitles[internPage],
          )}

          {error && (
            <p role="alert" style={{ color: '#dc2626' }}>
              {error}
            </p>
          )}

          <div className="admin-page-content wt-content">
            <InternDigitalLogbook
              page={internPage}
              onNavigate={setInternPage}
              firstName={
                currentUser.fullName.split(' ')[0]
              }
            />
          </div>
        </main>
      </div>
    )
  }

  if (currentUser) {
    return (
      <div className="login-page">
        <div className="login-content">
          <div className="login-card">
            <div className="login-heading">
              <h2>
                Welcome, {currentUser.fullName}
              </h2>
              <p>You're signed in to WorkTrail.</p>
            </div>

            <p>{currentUser.email}</p>
            <p>{currentUser.role}</p>

            {error && (
              <p role="alert" style={{ color: '#dc2626' }}>
                {error}
              </p>
            )}

            <button
              type="button"
              className="login-button"
              onClick={() => void handleLogout()}
              disabled={isSigningOut}
            >
              {isSigningOut
                ? 'Signing out...'
                : 'Sign out'}
            </button>
          </div>
        </div>
      </div>
    )
  }

  return (
    <div className="login-page">
      <div className="login-brand">
        <div className="brand-logo">▤</div>

        <h1>
          worktrail
          <span className="wt-brand-dot">.</span>
        </h1>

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
          <div className="mobile-logo">▤</div>

          <div className="login-heading">
            <h2>Welcome back</h2>
            <p>
              Sign in to your WorkTrail account
              to continue.
            </p>
          </div>

          {forgotPasswordOpen ? (
            <>
              <div className="login-heading" style={{ marginTop: 12 }}>
                <h2>Reset your password</h2>
                <p>Enter your work email to request a secure password-reset link.</p>
              </div>
              <form onSubmit={(event) => void handleForgotPassword(event)}>
                <div className="form-group">
                  <label htmlFor="reset-email">Email address</label>
                  <input
                    id="reset-email"
                    type="email"
                    placeholder="you@company.co.za"
                    value={resetEmail}
                    onChange={(event) => setResetEmail(event.target.value)}
                    autoComplete="email"
                    required
                    disabled={resetLoading}
                  />
                </div>
                {resetError && (
                  <p role="alert" style={{ color: '#dc2626', fontSize: 14 }}>
                    {resetError}
                  </p>
                )}
                {resetMessage && (
                  <p role="status" style={{ color: '#15803d', fontSize: 14 }}>
                    {resetMessage}
                  </p>
                )}
                <button type="submit" className="login-button" disabled={resetLoading}>
                  {resetLoading ? 'Sending request...' : 'Send reset link'}
                </button>
              </form>
              <button
                type="button"
                onClick={() => {
                  setForgotPasswordOpen(false)
                  setResetError('')
                  setResetMessage('')
                }}
                style={{ marginTop: 16, border: 0, background: 'transparent',
                  cursor: 'pointer', color: 'inherit', textDecoration: 'underline' }}
              >
                Back to sign in
              </button>
            </>
          ) : (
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
                  type={
                    showPassword
                      ? 'text'
                      : 'password'
                  }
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
              <div style={{ textAlign: 'right', marginTop: 8, marginBottom: 16 }}>
                <button
                  type="button"
                  onClick={() => {
                    setResetEmail(email)
                    setResetError('')
                    setResetMessage('')
                    setForgotPasswordOpen(true)
                  }}
                  style={{ border: 0, background: 'transparent', cursor: 'pointer',
                    color: 'inherit', textDecoration: 'underline', fontSize: 14 }}
                >
                  Forgot password?
                </button>
              </div>
            </div>

            {error && (
              <p
                role="alert"
                style={{
                  color: '#dc2626',
                  fontSize: 14,
                  marginBottom: 16,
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
          )}

          <div className="login-help">
            <p>
              New to WorkTrail?
              <br />
              Contact your organisation administrator
              to request access.
            </p>
            <p style={{ marginTop: 16 }}>
              <a href="/register-business" className="wt-registration-link">
                Register your organisation
              </a>
            </p>
            <p style={{ marginTop: 12, fontSize: 13 }}>
              <a href="/terms" className="wt-registration-link">Terms and Conditions</a>
              {' · '}
              <a href="/privacy" className="wt-registration-link">Privacy Policy</a>
            </p>
          </div>
        </div>
      </div>
    </div>
  )
}

// Capture email tokens once, before React renders (including StrictMode).
// Keep tokens in memory only and remove them from the visible URL.
const publicPath = window.location.pathname.replace(/\/+$/, '') || '/'
const isInvitationPage =
  publicPath === '/accept-invitation'

const invitationToken = isInvitationPage
  ? new URLSearchParams(window.location.search).get('token') ?? ''
  : ''

if (isInvitationPage && window.location.search) {
  window.history.replaceState(
    window.history.state,
    '',
    window.location.pathname,
  )
}

const isBusinessTokenPage =
  publicPath === '/verify-business-email' ||
  publicPath === '/activate-business-account'
const businessToken = isBusinessTokenPage
  ? new URLSearchParams(window.location.search).get('token') ?? ''
  : ''

if (isBusinessTokenPage && window.location.search) {
  window.history.replaceState(window.history.state, '', window.location.pathname)
}

function WorkTrailApp() {
  switch (publicPath) {
    case '/accept-invitation':
      return <AcceptInvitation token={invitationToken} />
    case '/register-business':
      return <BusinessRegistration />
    case '/verify-business-email':
      return <BusinessEmailVerification token={businessToken} />
    case '/activate-business-account':
      return <BusinessAccountActivation token={businessToken} />
    case '/resend-business-email':
      return <BusinessEmailResend />
    case '/terms':
      return <TermsAndConditions />
    case '/privacy':
      return <PrivacyPolicy />
    default:
      return <App />
  }
}

export default WorkTrailApp
