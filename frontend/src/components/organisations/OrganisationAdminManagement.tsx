
import { useEffect, useState, type FormEvent } from 'react'
import { getOrganisations } from '../../services/organisationService'
import {
  createOrganisationAdmin,
  type OrganisationAdmin,
} from '../../services/organisationAdminService'
import type { Organisation } from '../../types/organisation'
import './OrganisationManagement.css'

export default function OrganisationAdminManagement() {
  const [organisations, setOrganisations] = useState<Organisation[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [loadError, setLoadError] = useState('')

  const [organisationId, setOrganisationId] = useState('')
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')

  const [isSubmitting, setIsSubmitting] = useState(false)
  const [formError, setFormError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')
  const [createdAdmin, setCreatedAdmin] =
    useState<OrganisationAdmin | null>(null)

  useEffect(() => {
    let cancelled = false

    async function loadOrganisations() {
      try {
        const data = await getOrganisations()

        if (!cancelled) {
          setOrganisations(data)
          setLoadError('')
        }
      } catch (error) {
        if (!cancelled) {
          setLoadError(
            error instanceof Error
              ? error.message
              : 'Unable to load organisations.'
          )
        }
      } finally {
        if (!cancelled) {
          setIsLoading(false)
        }
      }
    }

    void loadOrganisations()

    return () => {
      cancelled = true
    }
  }, [])

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (isSubmitting) return

    setFormError('')
    setSuccessMessage('')
    setCreatedAdmin(null)

    const selectedOrganisationId = Number(organisationId)
    const trimmedName = fullName.trim()
    const trimmedEmail = email.trim()

    if (
      !Number.isSafeInteger(selectedOrganisationId) ||
      selectedOrganisationId <= 0 ||
      !organisations.some(org => org.id === selectedOrganisationId)
    ) {
      setFormError('Please select a valid organisation.')
      return
    }

    if (!trimmedName || trimmedName.length > 150) {
      setFormError(
        'Full name is required and must not exceed 150 characters.'
      )
      return
    }

    if (!trimmedEmail || trimmedEmail.length > 255) {
      setFormError('Please enter a valid email address.')
      return
    }

    if (password.length < 12 || password.length > 72) {
      setFormError('Password must contain 12 to 72 characters.')
      return
    }

    setIsSubmitting(true)

    try {
      const created = await createOrganisationAdmin({
        organisationId: selectedOrganisationId,
        fullName: trimmedName,
        email: trimmedEmail,
        password,
      })

      setCreatedAdmin(created)
      setFullName('')
      setEmail('')
      setPassword('')

      setSuccessMessage(
        `${created.fullName} was registered successfully.`
      )
    } catch (error) {
      setFormError(
        error instanceof Error
          ? error.message
          : 'Unable to create organisation administrator.'
      )
    } finally {
      setIsSubmitting(false)
    }
  }

  const selectedOrganisation = organisations.find(
    organisation => organisation.id === Number(organisationId)
  )

  return (
    <div className="admin-page-content organisation-management">
      <section className="admin-section">
        <div className="admin-section-heading">
          <h2>Organisation administrators</h2>
          <p>
            Register administrators who will manage their
            organisation's internship activities on WorkTrail.
          </p>
        </div>

        {isLoading && (
          <p role="status">Loading organisations...</p>
        )}

        {loadError && (
          <p
            role="alert"
            className="organisation-message organisation-message-error"
          >
            {loadError}
          </p>
        )}

        {!isLoading && !loadError && organisations.length === 0 && (
          <p>
            No organisations are registered yet. Register an
            organisation before creating an administrator.
          </p>
        )}

        {successMessage && (
          <p
            role="status"
            className="organisation-message organisation-message-success"
          >
            {successMessage}
          </p>
        )}

        {!isLoading && !loadError && organisations.length > 0 && (
          <form
            className="organisation-form"
            onSubmit={handleSubmit}
          >
            <h3>Register an organisation administrator</h3>

            <div className="organisation-form-field">
              <label htmlFor="admin-organisation">
                Organisation
              </label>

              <select
                id="admin-organisation"
                className="organisation-input"
                value={organisationId}
                onChange={event =>
                  setOrganisationId(event.target.value)
                }
                required
                disabled={isSubmitting}
              >
                <option value="">Select an organisation</option>

                {organisations.map(organisation => (
                  <option
                    key={organisation.id}
                    value={organisation.id}
                  >
                    {organisation.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="organisation-form-field">
              <label htmlFor="admin-full-name">
                Full name
              </label>

              <input
                id="admin-full-name"
                className="organisation-input"
                type="text"
                value={fullName}
                onChange={event => setFullName(event.target.value)}
                placeholder="Enter administrator's full name"
                maxLength={150}
                autoComplete="off"
                required
                disabled={isSubmitting}
              />
            </div>

            <div className="organisation-form-field">
              <label htmlFor="admin-email">
                Email address
              </label>

              <input
                id="admin-email"
                className="organisation-input"
                type="email"
                value={email}
                onChange={event => setEmail(event.target.value)}
                placeholder="admin@company.co.za"
                maxLength={255}
                autoComplete="off"
                required
                disabled={isSubmitting}
              />
            </div>

            <div className="organisation-form-field">
              <label htmlFor="admin-password">
                Initial password
              </label>

              <input
                id="admin-password"
                className="organisation-input"
                type="password"
                value={password}
                onChange={event => setPassword(event.target.value)}
                minLength={12}
                maxLength={72}
                autoComplete="new-password"
                required
                disabled={isSubmitting}
              />

              <small>
                Use 12 to 72 characters. Do not reuse a personal password.
              </small>
            </div>

            {formError && (
              <p
                role="alert"
                className="organisation-message organisation-message-error"
              >
                {formError}
              </p>
            )}

            <div className="organisation-form-actions">
              <button
                type="submit"
                className="organisation-button"
                disabled={isSubmitting}
              >
                {isSubmitting
                  ? 'Creating administrator...'
                  : 'Register Administrator'}
              </button>
            </div>
          </form>
        )}
      </section>

      {createdAdmin && (
        <section className="admin-section">
          <div className="admin-section-heading">
            <h2>Administrator created</h2>
            <p>
              The new administrator account has been saved.
            </p>
          </div>

          <div className="organisation-summary">
            <div className="organisation-count">
              <span>Administrator</span>
              <strong>{createdAdmin.fullName}</strong>
            </div>
          </div>

          <p>
            <strong>Email:</strong> {createdAdmin.email}
          </p>

          <p>
            <strong>Organisation:</strong>{' '}
            {selectedOrganisation?.name ??
              `Organisation #${createdAdmin.organisationId}`}
          </p>

          <p>
            <strong>Role:</strong> Organisation Administrator
          </p>

          <p>
            <strong>Status:</strong>{' '}
            {createdAdmin.enabled ? 'Active' : 'Inactive'}
          </p>
        </section>
      )}
    </div>
  )
}
