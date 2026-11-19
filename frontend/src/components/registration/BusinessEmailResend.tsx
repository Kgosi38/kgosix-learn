import { useState, type FormEvent } from 'react'
import RegistrationLayout from './RegistrationLayout'

import {
  resendBusinessEmail,
} from '../../services/businessRegistrationService'

export default function BusinessEmailResend() {
  const [email, setEmail] = useState('')
  const [loading, setLoading] = useState(false)
  const [success, setSuccess] = useState('')
  const [error, setError] = useState('')

  async function handleSubmit(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()

    if (loading || success) return

    setError('')
    setSuccess('')
    setLoading(true)

    try {
      await resendBusinessEmail(
        email.trim().toLowerCase(),
      )

      setSuccess(
        'If your registration is eligible, a new verification or activation email will be requested. Please check your inbox and spam folder.',
      )
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to process your request.',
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
            Registration assistance
          </span>

          <h1>Request another email</h1>

          <p>
            Enter the email address used to register your
            organisation.
          </p>
        </div>

        <div className="wt-registration-message info">
          WorkTrail will request the appropriate verification
          or activation email based on your registration
          status, if eligible.
        </div>

        <form
          onSubmit={(event) => void handleSubmit(event)}
        >
          <div className="wt-registration-field">
            <label htmlFor="resend-business-email">
              Work email address
            </label>

            <input
              id="resend-business-email"
              type="email"
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@company.co.za"
              maxLength={255}
              disabled={loading || !!success}
              required
            />
          </div>

          {success && (
            <div
              className="wt-registration-message success"
              role="status"
            >
              {success}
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

          <div className="wt-registration-actions">
            <button
              type="submit"
              className="wt-registration-button full"
              disabled={loading || !!success}
            >
              {loading
                ? 'Sending request...'
                : success
                  ? 'Request submitted'
                  : 'Resend email'}
            </button>
          </div>
        </form>

        <p className="wt-registration-description">
          Email requests are subject to a five-minute
          cooldown. Previously issued links may become
          invalid when a replacement link is generated.
        </p>

        <div className="wt-registration-actions">
          <a
            href="/"
            className="wt-registration-link"
          >
            Return to sign in
          </a>
        </div>
      </div>
    </RegistrationLayout>
  )
}