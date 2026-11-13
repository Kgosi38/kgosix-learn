
import { useEffect, useState, type FormEvent } from 'react'
import {
  createOrganisation,
  getOrganisations,
} from '../../services/organisationService'
import type { Organisation } from '../../types/organisation'
import './OrganisationManagement.css'

function formatDate(dateString: string): string {
  const date = new Date(dateString)

  if (Number.isNaN(date.getTime())) {
    return 'Date unavailable'
  }

  return new Intl.DateTimeFormat('en-ZA', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }).format(date)
}

export default function OrganisationManagement() {
  const [organisations, setOrganisations] = useState<Organisation[]>([])
  const [search, setSearch] = useState('')
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState('')

  const [showForm, setShowForm] = useState(false)
  const [name, setName] = useState('')
  const [contactEmail, setContactEmail] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [formError, setFormError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  useEffect(() => {
    let cancelled = false

    async function loadOrganisations() {
      try {
        const data = await getOrganisations()

        if (!cancelled) {
          setOrganisations(data)
          setError('')
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof Error
              ? err.message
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

    const trimmedName = name.trim()
    const trimmedEmail = contactEmail.trim()

    if (!trimmedName) {
      setFormError('Organisation name is required.')
      return
    }

    if (trimmedName.length > 150) {
      setFormError('Organisation name must not exceed 150 characters.')
      return
    }

    if (!trimmedEmail) {
      setFormError('Contact email is required.')
      return
    }

    if (trimmedEmail.length > 255) {
      setFormError('Contact email must not exceed 255 characters.')
      return
    }

    setIsSubmitting(true)

    try {
      const created = await createOrganisation({
        name: trimmedName,
        contactEmail: trimmedEmail,
      })

      setOrganisations(previous => [...previous, created])
      setName('')
      setContactEmail('')
      setSearch('')
      setShowForm(false)

      setSuccessMessage(
        `${created.name} was registered successfully.`
      )
    } catch (err) {
      setFormError(
        err instanceof Error
          ? err.message
          : 'Unable to register organisation.'
      )
    } finally {
      setIsSubmitting(false)
    }
  }

  const query = search.trim().toLowerCase()

  const filteredOrganisations = organisations.filter(organisation =>
    organisation.name.toLowerCase().includes(query) ||
    organisation.contactEmail.toLowerCase().includes(query)
  )

  return (
    <div className="admin-page-content organisation-management">
      <section className="admin-section">
        <div className="organisation-toolbar">
          <div className="admin-section-heading">
            <h2>Organisation management</h2>
            <p>Manage companies registered on WorkTrail.</p>
          </div>

          <button
            type="button"
            className={`organisation-button ${
              showForm ? 'organisation-button-secondary' : ''
            }`}
            disabled={isSubmitting}
            onClick={() => {
              setShowForm(previous => !previous)
              setFormError('')
              setSuccessMessage('')
            }}
          >
            {showForm ? 'Cancel' : '+ Add Organisation'}
          </button>
        </div>

        {successMessage && (
          <p
            role="status"
            className="organisation-message organisation-message-success"
          >
            {successMessage}
          </p>
        )}

        {showForm && (
          <form className="organisation-form" onSubmit={handleSubmit}>
            <h3>Register a new organisation</h3>

            <div className="organisation-form-field">
              <label htmlFor="new-organisation-name">
                Organisation name
              </label>
              <input
                id="new-organisation-name"
                className="organisation-input"
                type="text"
                value={name}
                onChange={event => setName(event.target.value)}
                placeholder="Enter organisation name"
                maxLength={150}
                required
                disabled={isSubmitting}
              />
            </div>

            <div className="organisation-form-field">
              <label htmlFor="new-organisation-email">
                Contact email
              </label>
              <input
                id="new-organisation-email"
                className="organisation-input"
                type="email"
                value={contactEmail}
                onChange={event => setContactEmail(event.target.value)}
                placeholder="contact@company.co.za"
                maxLength={255}
                required
                disabled={isSubmitting}
              />
            </div>

            {formError && (
              <p
                role="alert"
                className="organisation-message organisation-message-error"
              >
                {formError}
              </p>
            )}

            <button
              type="submit"
              className="organisation-button"
              disabled={isSubmitting}
            >
              {isSubmitting
                ? 'Registering...'
                : 'Register Organisation'}
            </button>
          </form>
        )}

        <div className="organisation-summary">
          <div className="organisation-count">
            <span>Total organisations</span>
            <strong>{organisations.length}</strong>
          </div>

          <div className="organisation-search">
            <label htmlFor="organisation-search">
              Search organisations
            </label>

            <input
              id="organisation-search"
              className="organisation-input"
              type="search"
              placeholder="Search by name or email..."
              value={search}
              onChange={event => setSearch(event.target.value)}
            />
          </div>
        </div>
      </section>

      <section className="admin-section">
        <div className="admin-section-heading">
          <h2>Registered organisations</h2>
          <p>
            {filteredOrganisations.length} organisation(s) displayed
          </p>
        </div>

        {isLoading && (
          <p role="status">Loading organisations...</p>
        )}

        {error && (
          <p
            role="alert"
            className="organisation-message organisation-message-error"
          >
            {error}
          </p>
        )}

        {!isLoading &&
          !error &&
          filteredOrganisations.length === 0 && (
            <p>
              {query
                ? 'No organisations match your search.'
                : 'No organisations have been registered yet.'}
            </p>
          )}

        {!isLoading &&
          !error &&
          filteredOrganisations.length > 0 && (
            <div className="organisation-table-wrapper">
              <table className="organisation-table">
                <thead>
                  <tr>
                    <th scope="col">ID</th>
                    <th scope="col">Organisation</th>
                    <th scope="col">Contact email</th>
                    <th scope="col">Registered</th>
                  </tr>
                </thead>

                <tbody>
                  {filteredOrganisations.map(organisation => (
                    <tr key={organisation.id}>
                      <td>#{organisation.id}</td>
                      <td className="organisation-name">
                        {organisation.name}
                      </td>
                      <td>{organisation.contactEmail}</td>
                      <td>{formatDate(organisation.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
      </section>
    </div>
  )
}
