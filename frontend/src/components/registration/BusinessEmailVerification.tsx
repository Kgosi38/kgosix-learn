import { useState } from 'react'
import RegistrationLayout from './RegistrationLayout'
import {
  verifyBusinessEmail,
} from '../../services/businessRegistrationService'

type Props = {
  token: string
}

export default function BusinessEmailVerification({ token }: Props) {
  const [loading, setLoading] = useState(false)
  const [verified, setVerified] = useState(false)
  const [error, setError] = useState('')

  const validToken = /^[a-f0-9]{64}$/.test(token)

  async function handleVerify() {
    if (loading || !validToken || verified) return

    setLoading(true)
    setError('')

    try {
      await verifyBusinessEmail(token)
      setVerified(true)
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to verify your email address.',
      )
    } finally {
      setLoading(false)
    }
  }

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
            {verified ? (
              <>
                <circle cx="12" cy="12" r="9" />
                <path d="m8 12 3 3 5-6" />
              </>
            ) : (
              <>
                <rect x="3" y="5" width="18" height="14" rx="2" />
                <path d="m3 6 9 7 9-7" />
              </>
            )}
          </svg>
        </div>

        <h1>
          {verified
            ? 'Email verified successfully'
            : 'Verify your email'}
        </h1>

        {verified ? (
          <>
            <div
              className="wt-registration-message success"
              role="status"
            >
              Your email address has been successfully verified.
              Your registration is ready for account activation.
            </div>

            <h2>You're almost there!</h2>

            <p className="wt-registration-description">
              Check your inbox for your WorkTrail account
              activation email.
            </p>

            <div
              className="wt-registration-message info"
              style={{ textAlign: 'left' }}
            >
              <strong>What happens next?</strong>

              <ol style={{ paddingLeft: 22, lineHeight: 1.9 }}>
                <li>Open your account activation email.</li>
                <li>Create your secure password.</li>
                <li>Activate your organisation workspace.</li>
                <li>Sign in to WorkTrail.</li>
              </ol>

              No manual approval is required.
            </div>

            <p className="wt-registration-description">
              If you cannot find your activation email,
              check your spam or junk folder.
            </p>

            <a
              href="/resend-business-email"
              className="wt-registration-button secondary full"
            >
              Request another email
            </a>

            <div className="wt-registration-actions">
              <a
                href="/"
                className="wt-registration-link"
              >
                Return to sign in
              </a>
            </div>
          </>
        ) : (
          <>
            <p className="wt-registration-description">
              Confirm your email address to continue setting up
              your WorkTrail organisation account.
            </p>

            <div className="wt-registration-message info">
              Once your email is verified, you can proceed
              directly to account activation.
            </div>

            {!validToken && (
              <div
                className="wt-registration-message error"
                role="alert"
              >
                This verification link is missing or invalid.
                Please request a new email.
              </div>
            )}

            {error && (
              <div
                className="wt-registration-message error"
                role="alert"
              >
                {error}
              </div>
            )}

            <button
              type="button"
              className="wt-registration-button full"
              disabled={loading || !validToken}
              onClick={() => void handleVerify()}
            >
              {loading
                ? 'Verifying your email...'
                : 'Verify email address'}
            </button>

            <div className="wt-registration-actions">
              <a
                href="/resend-business-email"
                className="wt-registration-link"
              >
                Request another email
              </a>
            </div>
          </>
        )}
      </div>
    </RegistrationLayout>
  )
}