import { useState, type FormEvent } from 'react'
import RegistrationLayout from './RegistrationLayout'
import {
  acceptInvitation,
} from '../../services/userInvitationService'

type Props = {
  token: string
}

export default function AcceptInvitation({ token }: Props) {
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [activated, setActivated] = useState(false)
  const [error, setError] = useState('')

  const validToken = /^[a-f0-9]{64}$/.test(token)

  const validPassword =
    password.length >= 12 &&
    password.trim().length > 0 &&
    new TextEncoder().encode(password).length <= 72

  const passwordsMatch =
    confirmPassword.length > 0 &&
    password === confirmPassword

  async function handleActivate(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()

    if (loading || activated || !validToken) return

    setError('')

    if (!validPassword) {
      setError(
        'Use a password of at least 12 characters and no more than 72 UTF-8 bytes.',
      )
      return
    }

    if (!passwordsMatch) {
      setError('Your passwords do not match.')
      return
    }

    setLoading(true)

    try {
      await acceptInvitation({
        token,
        password,
        confirmPassword,
      })

      setPassword('')
      setConfirmPassword('')
      setShowPassword(false)
      setActivated(true)
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to activate your account.',
      )
    } finally {
      setLoading(false)
    }
  }

  if (activated) {
    return (
      <RegistrationLayout narrow>
        <div className="wt-registration-card wt-registration-centred">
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

          <h1>Welcome to WorkTrail</h1>

          <div
            className="wt-registration-message success"
            role="status"
          >
            Your account has been successfully activated.
          </div>

          <p className="wt-registration-description">
            Your account is now connected to the
            organisation that invited you.
          </p>

          <p className="wt-registration-description">
            Sign in using your invited email address
            and the password you have just created.
          </p>

          <a
            href="/"
            className="wt-registration-button full"
          >
            Sign in to WorkTrail
          </a>
        </div>
      </RegistrationLayout>
    )
  }

  return (
    <RegistrationLayout narrow>
      <div className="wt-registration-card">
        <div className="wt-registration-result-icon">
          <svg
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.7"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
          >
            <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" />
            <circle cx="12" cy="7" r="4" />
            <path d="m17 10 2 2 4-4" />
          </svg>
        </div>

        <div className="wt-registration-intro">
          <span className="wt-registration-eyebrow">
            Your WorkTrail account
          </span>

          <h1>Activate your account</h1>

          <p>
            You have been invited to join WorkTrail.
            Create your private password to get started.
          </p>
        </div>

        {!validToken ? (
          <>
            <div
              className="wt-registration-message error"
              role="alert"
            >
              This invitation link is missing or invalid.
              Please reopen the original invitation email
              or contact your organisation administrator
              for a new invitation.
            </div>

            <a
              href="/"
              className="wt-registration-button secondary full"
            >
              Return to sign in
            </a>
          </>
        ) : (
          <form
            onSubmit={(event) =>
              void handleActivate(event)
            }
          >
            <fieldset
              disabled={loading}
              style={{
                border: 0,
                padding: 0,
                margin: 0,
                minWidth: 0,
              }}
            >
              <div className="wt-registration-field">
                <label htmlFor="invitation-password">
                  Create password
                </label>

                <input
                  id="invitation-password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="new-password"
                  placeholder="Enter your new password"
                  value={password}
                  onChange={(event) =>
                    setPassword(event.target.value)
                  }
                  minLength={12}
                  maxLength={72}
                  required
                />
              </div>

              <div className="wt-registration-field">
                <label htmlFor="invitation-confirm-password">
                  Confirm password
                </label>

                <input
                  id="invitation-confirm-password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="new-password"
                  placeholder="Confirm your new password"
                  value={confirmPassword}
                  onChange={(event) =>
                    setConfirmPassword(event.target.value)
                  }
                  minLength={12}
                  maxLength={72}
                  required
                />
              </div>

              <label className="wt-registration-check">
                <input
                  type="checkbox"
                  checked={showPassword}
                  onChange={(event) =>
                    setShowPassword(event.target.checked)
                  }
                />

                <span>Show passwords</span>
              </label>

              <div
                style={{
                  background: '#f5f8f6',
                  border: '1px solid #dce7df',
                  borderRadius: 12,
                  padding: 16,
                  marginTop: 16,
                  marginBottom: 16,
                }}
              >
                <strong
                  style={{
                    fontSize: 14,
                    color: '#176644',
                  }}
                >
                  Password requirements
                </strong>

                <div
                  style={{
                    display: 'grid',
                    gap: 10,
                    marginTop: 12,
                  }}
                >
                  <PasswordRequirement
                    fulfilled={password.length >= 12}
                    label="At least 12 characters"
                  />

                  <PasswordRequirement
                    fulfilled={validPassword}
                    label="Valid password length and content"
                  />

                  <PasswordRequirement
                    fulfilled={passwordsMatch}
                    label="Passwords match"
                  />
                </div>
              </div>

              <div className="wt-registration-message info">
                Your password is private. Your
                organisation administrator does not
                need to know it.
              </div>

              <p
                style={{
                  fontSize: 13,
                  lineHeight: 1.7,
                  color: '#64748b',
                }}
              >
                Please review our{' '}

                <a
                  href="/terms"
                  target="_blank"
                  rel="noopener noreferrer"
                  className="wt-registration-link"
                >
                  Terms and Conditions
                </a>

                {' '}and{' '}

                <a
                  href="/privacy"
                  target="_blank"
                  rel="noopener noreferrer"
                  className="wt-registration-link"
                >
                  Privacy Policy
                </a>

                {' '}before activating your account.
              </p>

              {error && (
                <div
                  className="wt-registration-message error"
                  role="alert"
                >
                  {error}
                </div>
              )}

              <div className="wt-registration-actions">
                <button
                  type="submit"
                  className="wt-registration-button full"
                  disabled={
                    loading ||
                    !validPassword ||
                    !passwordsMatch
                  }
                >
                  {loading
                    ? 'Activating account...'
                    : 'Activate my account'}
                </button>
              </div>
            </fieldset>
          </form>
        )}

        <div className="wt-registration-actions">
          <a
            href="/"
            className="wt-registration-link"
          >
            Already have an account? Sign in
          </a>
        </div>
      </div>
    </RegistrationLayout>
  )
}

type PasswordRequirementProps = {
  fulfilled: boolean
  label: string
}

function PasswordRequirement({
  fulfilled,
  label,
}: PasswordRequirementProps) {
  return (
    <div
      style={{
        display: 'flex',
        alignItems: 'center',
        gap: 10,
        fontSize: 13,
        color: fulfilled ? '#176644' : '#64748b',
      }}
    >
      <svg
        width="18"
        height="18"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
        aria-hidden="true"
      >
        <circle cx="12" cy="12" r="9" />

        {fulfilled && (
          <path d="m8 12 3 3 5-6" />
        )}
      </svg>

      <span>{label}</span>
    </div>
  )
}