import { useState, type FormEvent } from 'react'
import RegistrationLayout from './RegistrationLayout'

import {
  activateBusinessAccount,
} from '../../services/businessRegistrationService'

type Props = {
  token: string
}

export default function BusinessAccountActivation({
  token,
}: Props) {
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [activated, setActivated] = useState(false)
  const [error, setError] = useState('')

  const validToken = /^[a-f0-9]{64}$/.test(token)

  async function handleActivate(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()

    if (loading || !validToken || activated) return

    setError('')

    if (
      password.length < 12 ||
      !password.trim() ||
      new TextEncoder().encode(password).length > 72
    ) {
      setError(
        'Use a password of at least 12 characters and no more than 72 UTF-8 bytes.',
      )
      return
    }

    if (password !== confirmPassword) {
      setError('Your passwords do not match.')
      return
    }

    setLoading(true)

    try {
      await activateBusinessAccount(
        token,
        password,
        confirmPassword,
      )

      setPassword('')
      setConfirmPassword('')
      setActivated(true)
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to activate your business account.',
      )
    } finally {
      setLoading(false)
    }
  }

  return (
    <RegistrationLayout narrow>
      <div className="wt-registration-card">

        <div className="wt-registration-intro">
          <span className="wt-registration-eyebrow">
            Organisation account setup
          </span>

          <h1>
            {activated
              ? 'Welcome to WorkTrail!'
              : 'Create your password'}
          </h1>

          <p>
            {activated
              ? 'Your organisation workspace is ready.'
              : 'Complete your account setup by creating a secure password.'}
          </p>
        </div>

        {activated ? (
          <>
            <div className="wt-registration-result-icon">
              <svg
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="1.8"
                strokeLinecap="round"
                strokeLinejoin="round"
                aria-hidden="true"
              >
                <circle cx="12" cy="12" r="9" />
                <path d="m8 12 3 3 5-6" />
              </svg>
            </div>

            <div
              className="wt-registration-message success"
              role="status"
            >
              Your organisation has been activated
              successfully. You can now sign in as the
              organisation administrator.
            </div>

            <div className="wt-registration-message info">
              <strong>Get started with WorkTrail</strong>

              <ul style={{ paddingLeft: 22, lineHeight: 1.9 }}>
                <li>Manage your organisation.</li>
                <li>Add interns and supervisors.</li>
                <li>Create internship programmes.</li>
                <li>Manage digital logbooks.</li>
                <li>Monitor workplace learning progress.</li>
              </ul>
            </div>

            <a
              href="/"
              className="wt-registration-button full"
            >
              Sign in to WorkTrail
            </a>
          </>
        ) : (
          <>
            {!validToken && (
              <div
                className="wt-registration-message error"
                role="alert"
              >
                This activation link is missing or invalid.
                Please request another email.
              </div>
            )}

            <form
              onSubmit={(event) =>
                void handleActivate(event)
              }
            >
              <div
                className="wt-registration-field"
                style={{ marginBottom: 18 }}
              >
                <label htmlFor="activation-password">
                  Create password
                </label>

                <input
                  id="activation-password"
                  type={showPassword ? 'text' : 'password'}
                  value={password}
                  onChange={(e) =>
                    setPassword(e.target.value)
                  }
                  autoComplete="new-password"
                  minLength={12}
                  maxLength={72}
                  placeholder="At least 12 characters"
                  disabled={loading || !validToken}
                  required
                />
              </div>

              <div className="wt-registration-field">
                <label htmlFor="confirm-activation-password">
                  Confirm password
                </label>

                <input
                  id="confirm-activation-password"
                  type={showPassword ? 'text' : 'password'}
                  value={confirmPassword}
                  onChange={(e) =>
                    setConfirmPassword(e.target.value)
                  }
                  autoComplete="new-password"
                  minLength={12}
                  maxLength={72}
                  placeholder="Re-enter your password"
                  disabled={loading || !validToken}
                  required
                />
              </div>

              <label className="wt-registration-check">
                <input
                  type="checkbox"
                  checked={showPassword}
                  onChange={(e) =>
                    setShowPassword(e.target.checked)
                  }
                />

                <span>Show passwords</span>
              </label>

              <div className="wt-registration-message info">
                <strong>Password requirements</strong>

                <ul style={{ paddingLeft: 22, lineHeight: 1.8 }}>
                  <li>At least 12 characters.</li>
                  <li>No more than 72 UTF-8 bytes.</li>
                  <li>Use a unique password.</li>
                  <li>Both passwords must match.</li>
                </ul>
              </div>

              {error && (
                <div
                  className="wt-registration-message error"
                  role="alert"
                >
                  {error}
                </div>
              )}

              <button
                type="submit"
                className="wt-registration-button full"
                disabled={loading || !validToken}
              >
                {loading
                  ? 'Creating your workspace...'
                  : 'Activate organisation account'}
              </button>
            </form>

            <div className="wt-registration-actions">
              <a
                href="/resend-business-email"
                className="wt-registration-link"
              >
                Request another activation email
              </a>
            </div>
          </>
        )}
      </div>
    </RegistrationLayout>
  )
}