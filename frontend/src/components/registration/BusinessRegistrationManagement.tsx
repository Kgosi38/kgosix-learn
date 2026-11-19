import { useEffect, useState, type FormEvent } from 'react'

import {
  getBusinessRegistrations,
  approveBusinessRegistration,
  rejectBusinessRegistration,
  type BusinessRegistrationResponse,
  type BusinessRegistrationStatus,
} from '../../services/businessRegistrationService'

import './BusinessRegistration.css'

type StatusFilter = BusinessRegistrationStatus | 'ALL'

const statusLabels: Record<BusinessRegistrationStatus, string> = {
  PENDING_VERIFICATION: 'Awaiting email verification',
  PENDING_APPROVAL: 'Legacy approval required',
  APPROVED: 'Awaiting account activation',
  REJECTED: 'Rejected',
  ACTIVATED: 'Activated',
}

function formatDate(value: string | null): string {
  if (!value) return 'Not available'

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) {
    return 'Not available'
  }

  return date.toLocaleString('en-ZA', {
    dateStyle: 'medium',
    timeStyle: 'short',
  })
}

function getErrorMessage(error: unknown): string {
  return error instanceof Error
    ? error.message
    : 'Unable to complete this action.'
}

function canReject(
  application: BusinessRegistrationResponse,
): boolean {
  return (
    application.organisationId === null &&
    (
      application.status === 'PENDING_VERIFICATION' ||
      application.status === 'PENDING_APPROVAL' ||
      application.status === 'APPROVED'
    )
  )
}

export default function BusinessRegistrationManagement() {
  const [applications, setApplications] =
    useState<BusinessRegistrationResponse[]>([])

  const [filter, setFilter] =
    useState<StatusFilter>('ALL')

  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [refreshKey, setRefreshKey] = useState(0)

  const [loadError, setLoadError] = useState('')
  const [actionError, setActionError] = useState('')
  const [success, setSuccess] = useState('')

  const [processingId, setProcessingId] =
    useState<number | null>(null)

  const [approvalId, setApprovalId] =
    useState<number | null>(null)

  const [rejectionId, setRejectionId] =
    useState<number | null>(null)

  const [rejectionReason, setRejectionReason] =
    useState('')

  useEffect(() => {
    let cancelled = false

    async function loadApplications() {
      setLoading(true)
      setLoadError('')

      try {
        const data = await getBusinessRegistrations()

        if (!cancelled) {
          setApplications(data)
        }
      } catch (err) {
        if (!cancelled) {
          setApplications([])
          setLoadError(getErrorMessage(err))
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    void loadApplications()

    return () => {
      cancelled = true
    }
  }, [refreshKey])

  const pendingVerification = applications.filter(
    (item) => item.status === 'PENDING_VERIFICATION',
  ).length

  const legacyApproval = applications.filter(
    (item) => item.status === 'PENDING_APPROVAL',
  ).length

  const awaitingActivation = applications.filter(
    (item) => item.status === 'APPROVED',
  ).length

  const activated = applications.filter(
    (item) => item.status === 'ACTIVATED',
  ).length

  const rejected = applications.filter(
    (item) => item.status === 'REJECTED',
  ).length

  const emailVerified = applications.filter(
    (item) => item.emailVerifiedAt !== null,
  ).length

  const searchQuery = search.trim().toLowerCase()

  const filteredApplications = applications.filter(
    (application) => {
      const matchesStatus =
        filter === 'ALL' ||
        application.status === filter

      const matchesSearch =
        !searchQuery ||
        [
          application.organisationName,
          application.registrationNumber,
          application.representativeName,
          application.email,
          application.industry,
        ].some((value) =>
          value.toLowerCase().includes(searchQuery),
        )

      return matchesStatus && matchesSearch
    },
  )

  function clearActions() {
    setApprovalId(null)
    setRejectionId(null)
    setRejectionReason('')
    setActionError('')
    setSuccess('')
  }

  function updateApplication(
    updated: BusinessRegistrationResponse,
  ) {
    setApplications((previous) =>
      previous.map((application) =>
        application.id === updated.id
          ? updated
          : application,
      ),
    )
  }

  async function handleApprove(id: number) {
    if (processingId !== null || loading) return

    setActionError('')
    setSuccess('')
    setProcessingId(id)

    try {
      const updated =
        await approveBusinessRegistration(id)

      updateApplication(updated)
      setApprovalId(null)

      setSuccess(
        `${updated.organisationName} is now eligible for account activation. An activation email has been requested.`,
      )
    } catch (err) {
      setActionError(getErrorMessage(err))
    } finally {
      setProcessingId(null)
    }
  }

  async function handleReject(
    event: FormEvent<HTMLFormElement>,
    id: number,
  ) {
    event.preventDefault()

    if (processingId !== null || loading) return

    const reason = rejectionReason.trim()

    if (reason.length < 5 || reason.length > 500) {
      setActionError(
        'Provide a rejection reason between 5 and 500 characters.',
      )
      return
    }

    setActionError('')
    setSuccess('')
    setProcessingId(id)

    try {
      const updated =
        await rejectBusinessRegistration(id, reason)

      updateApplication(updated)
      setRejectionId(null)
      setRejectionReason('')

      setSuccess(
        `${updated.organisationName}'s registration has been rejected. Existing registration links are now invalid.`,
      )
    } catch (err) {
      setActionError(getErrorMessage(err))
    } finally {
      setProcessingId(null)
    }
  }

  return (
    <div className="admin-page-content wt-content">
      <div className="wt-registration-management">

        {/* DASHBOARD OVERVIEW */}

        <section className="admin-section">
          <div className="admin-section-heading">
            <h2>Business registration monitoring</h2>

            <p>
              Monitor organisations joining WorkTrail and
              manage registration activity.
            </p>
          </div>

          <div
            className="wt-registration-message info"
            style={{ marginBottom: 24 }}
          >
            <div
              style={{
                display: 'flex',
                alignItems: 'flex-start',
                gap: 14,
              }}
            >
              <svg
                width="28"
                height="28"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="1.7"
                strokeLinecap="round"
                strokeLinejoin="round"
                aria-hidden="true"
                style={{ flexShrink: 0 }}
              >
                <path d="m13 2-9 12h7l-1 8 10-12h-7l1-8Z" />
              </svg>

              <div>
                <strong>
                  Self-service registration enabled
                </strong>

                <p style={{ marginBottom: 0 }}>
                  Eligible businesses can verify their
                  email address and activate their own
                  organisation account without manual
                  approval.
                </p>
              </div>
            </div>
          </div>

          {/* REGISTRATION STATISTICS */}

          <div className="admin-stats">
            {[
              {
                label: 'Total registrations',
                value: applications.length,
              },
              {
                label: 'Awaiting verification',
                value: pendingVerification,
              },
              {
                label: 'Email verified',
                value: emailVerified,
              },
              {
                label: 'Awaiting activation',
                value: awaitingActivation,
              },
              {
                label: 'Activated organisations',
                value: activated,
              },
              {
                label: 'Rejected registrations',
                value: rejected,
              },
              {
                label: 'Legacy approvals',
                value: legacyApproval,
              },
            ].map((stat) => (
              <div
                className="admin-stat-card"
                key={stat.label}
              >
                <span>{stat.label}</span>

                <strong>
                  {loading || loadError
                    ? '...'
                    : stat.value}
                </strong>
              </div>
            ))}
          </div>

          <p className="wt-registration-description">
            Email verification confirms email ownership.
            It does not independently verify a company's
            legal identity or registration details.
          </p>
        </section>

        {/* SEARCH AND FILTER */}

        <section className="admin-section">
          <div className="wt-registration-toolbar">

            <div
              className="wt-registration-field"
              style={{ flex: 1, minWidth: 200 }}
            >
              <label htmlFor="application-search">
                Search registrations
              </label>

              <input
                id="application-search"
                value={search}
                onChange={(e) =>
                  setSearch(e.target.value)
                }
                placeholder="Company, email or registration number"
              />
            </div>

            <div className="wt-registration-field">
              <label htmlFor="application-filter">
                Registration status
              </label>

              <select
                id="application-filter"
                value={filter}
                onChange={(e) =>
                  setFilter(
                    e.target.value as StatusFilter,
                  )
                }
              >
                <option value="ALL">
                  All registrations
                </option>

                {Object.entries(statusLabels).map(
                  ([value, label]) => (
                    <option key={value} value={value}>
                      {label}
                    </option>
                  ),
                )}
              </select>
            </div>

            <button
              type="button"
              className="wt-registration-button secondary"
              disabled={
                loading || processingId !== null
              }
              onClick={() => {
                clearActions()
                setRefreshKey((value) => value + 1)
              }}
            >
              {loading
                ? 'Refreshing...'
                : 'Refresh registrations'}
            </button>
          </div>

          {!loading && !loadError && (
            <p className="wt-registration-description">
              Showing {filteredApplications.length} of{' '}
              {applications.length} registrations
            </p>
          )}
        </section>

        {/* FEEDBACK MESSAGES */}

        {loadError && (
          <div
            className="wt-registration-message error"
            role="alert"
          >
            {loadError}
          </div>
        )}

        {actionError && (
          <div
            className="wt-registration-message error"
            role="alert"
          >
            {actionError}
          </div>
        )}

        {success && (
          <div
            className="wt-registration-message success"
            role="status"
          >
            {success}
          </div>
        )}

        {/* LOADING STATE */}

        {loading && (
          <section className="admin-section">
            <p role="status">
              Loading business registrations...
            </p>
          </section>
        )}

        {/* EMPTY STATE */}

        {!loading &&
          !loadError &&
          filteredApplications.length === 0 && (
            <section className="admin-section wt-registration-centred">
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
                  <rect
                    x="3"
                    y="3"
                    width="18"
                    height="18"
                    rx="2"
                  />
                  <path d="M7 8h10M7 12h10M7 16h6" />
                </svg>
              </div>

              <h3>No registrations found</h3>

              <p className="wt-registration-description">
                New business registrations will appear
                here. Try changing your search or status
                filter.
              </p>
            </section>
          )}

        {/* REGISTRATION CARDS */}

        {!loading && !loadError && (
          <div className="wt-registration-list">

            {filteredApplications.map((application) => (
              <article
                key={application.id}
                className="wt-application-card"
              >

                {/* BUSINESS HEADER */}

                <div className="wt-application-heading">
                  <div>
                    <h3>
                      {application.organisationName}
                    </h3>

                    <p className="wt-registration-description">
                      Registration #{application.id}
                    </p>
                  </div>

                  <span
                    className={
                      `wt-application-badge ${application.status.toLowerCase()}`
                    }
                  >
                    {statusLabels[application.status]}
                  </span>
                </div>

                {/* BUSINESS INFORMATION */}

                <div className="wt-application-details">
                  <div>
                    <span>Registration number</span>
                    <strong>
                      {application.registrationNumber}
                    </strong>
                  </div>

                  <div>
                    <span>Industry</span>
                    <strong>
                      {application.industry}
                    </strong>
                  </div>

                  <div>
                    <span>Estimated interns</span>
                    <strong>
                      {application.estimatedInterns}
                    </strong>
                  </div>

                  <div>
                    <span>Representative</span>
                    <strong>
                      {application.representativeName}
                    </strong>
                  </div>

                  <div>
                    <span>Email address</span>
                    <strong>
                      {application.email}
                    </strong>
                  </div>

                  <div>
                    <span>Contact number</span>
                    <strong>
                      {application.contactNumber}
                    </strong>
                  </div>

                  <div>
                    <span>Registration received</span>
                    <strong>
                      {formatDate(application.createdAt)}
                    </strong>
                  </div>

                  <div>
                    <span>Email verification</span>

                    <strong
                      style={{
                        color: application.emailVerifiedAt
                          ? '#176644'
                          : undefined,
                      }}
                    >
                      {application.emailVerifiedAt
                        ? 'Verified'
                        : 'Not verified'}
                    </strong>

                    {application.emailVerifiedAt && (
                      <span>
                        {formatDate(
                          application.emailVerifiedAt,
                        )}
                      </span>
                    )}
                  </div>

                  <div>
                    <span>Organisation ID</span>
                    <strong>
                      {application.organisationId ??
                        'Not activated'}
                    </strong>
                  </div>

                  <div>
                    <span>Legal business identity</span>
                    <strong>
                      Not independently verified
                    </strong>
                  </div>
                </div>

                {/* LEGAL ACCEPTANCE RECORDS */}

                <section className="wt-registration-section">
                  <h2>Legal declarations</h2>

                  <div className="wt-application-details">

                    <div>
                      <span>Terms accepted</span>

                      <strong>
                        Version {application.termsVersion}
                      </strong>

                      <span>
                        {formatDate(
                          application.termsAcceptedAt,
                        )}
                      </span>
                    </div>

                    <div>
                      <span>Privacy acknowledged</span>

                      <strong>
                        Version{' '}
                        {application.privacyPolicyVersion}
                      </strong>

                      <span>
                        {formatDate(
                          application.privacyAcknowledgedAt,
                        )}
                      </span>
                    </div>

                    <div>
                      <span>Representative declaration</span>

                      <strong>
                        {application.representativeAuthorised
                          ? 'Declared authorised'
                          : 'Not declared'}
                      </strong>
                    </div>
                  </div>
                </section>

                {/* REGISTRATION STATUS */}

                {application.status ===
                  'PENDING_VERIFICATION' && (
                  <div className="wt-registration-message info">
                    Waiting for the representative to
                    verify their email address. No manual
                    approval is required after successful
                    verification.
                  </div>
                )}

                {application.status ===
                  'PENDING_APPROVAL' && (
                  <div className="wt-registration-message info">
                    This registration was submitted before
                    self-service onboarding was introduced.
                    It still requires legacy approval.
                  </div>
                )}

                {application.status === 'APPROVED' && (
                  <div className="wt-registration-message info">
                    <strong>
                      Ready for account activation
                    </strong>

                    <p>
                      {application.reviewedBy === null
                        ? 'The registration became eligible for activation automatically.'
                        : 'The registration was manually approved through the legacy process.'}
                    </p>

                    The representative must complete
                    password creation before the
                    organisation workspace is created.
                  </div>
                )}

                {application.status === 'ACTIVATED' && (
                  <div className="wt-registration-message success">
                    <strong>
                      Organisation successfully activated
                    </strong>

                    <p style={{ marginBottom: 0 }}>
                      Activated on{' '}
                      {formatDate(application.activatedAt)}.
                    </p>
                  </div>
                )}

                {/* ADMINISTRATIVE AUDIT INFORMATION */}

                {application.reviewedAt && (
                  <div className="wt-registration-message info">
                    Administrative review:{' '}
                    {formatDate(application.reviewedAt)}
                    <br />
                    Administrator ID:{' '}
                    {application.reviewedBy ?? 'Unknown'}
                  </div>
                )}

                {application.rejectionReason && (
                  <div className="wt-registration-message error">
                    <strong>Rejection reason:</strong>
                    <br />
                    {application.rejectionReason}
                  </div>
                )}

                {/* ADMINISTRATOR ACTIONS */}

                {canReject(application) && (
                  <>
                    {approvalId !== application.id &&
                      rejectionId !== application.id && (
                        <div className="wt-registration-actions">

                          <button
                            type="button"
                            className="wt-registration-button danger"
                            disabled={
                              processingId !== null
                            }
                            onClick={() => {
                              clearActions()
                              setRejectionId(
                                application.id,
                              )
                            }}
                          >
                            Reject registration
                          </button>

                          {application.status ===
                            'PENDING_APPROVAL' &&
                            application.emailVerifiedAt && (
                              <button
                                type="button"
                                className="wt-registration-button"
                                disabled={
                                  processingId !== null ||
                                  !application.representativeAuthorised
                                }
                                onClick={() => {
                                  clearActions()
                                  setApprovalId(
                                    application.id,
                                  )
                                }}
                              >
                                Approve legacy registration
                              </button>
                            )}
                        </div>
                      )}

                    {/* LEGACY APPROVAL CONFIRMATION */}

                    {approvalId === application.id &&
                      application.status ===
                        'PENDING_APPROVAL' && (
                        <div className="wt-registration-message info">
                          <strong>
                            Confirm legacy approval
                          </strong>

                          <p>
                            Confirm that you have
                            independently reviewed the
                            organisation's registration
                            details and representative
                            authority.
                          </p>

                          <p>
                            Approval permits account
                            activation but does not create
                            an active organisation account
                            immediately.
                          </p>

                          <div className="wt-registration-actions">
                            <button
                              type="button"
                              className="wt-registration-button secondary"
                              disabled={
                                processingId !== null
                              }
                              onClick={() =>
                                setApprovalId(null)
                              }
                            >
                              Cancel
                            </button>

                            <button
                              type="button"
                              className="wt-registration-button"
                              disabled={
                                processingId !== null
                              }
                              onClick={() =>
                                void handleApprove(
                                  application.id,
                                )
                              }
                            >
                              {processingId ===
                              application.id
                                ? 'Approving...'
                                : 'Confirm approval'}
                            </button>
                          </div>
                        </div>
                      )}

                    {/* REJECTION CONFIRMATION */}

                    {rejectionId === application.id && (
                      <form
                        className="wt-registration-section"
                        onSubmit={(event) =>
                          void handleReject(
                            event,
                            application.id,
                          )
                        }
                      >
                        <div className="wt-registration-message error">
                          <strong>
                            Reject this registration?
                          </strong>

                          <p>
                            This action will prevent account
                            activation and invalidate any
                            existing verification or
                            activation links.
                          </p>
                        </div>

                        <div className="wt-registration-field">
                          <label
                            htmlFor={`reason-${application.id}`}
                          >
                            Reason for rejection
                          </label>

                          <textarea
                            id={`reason-${application.id}`}
                            value={rejectionReason}
                            onChange={(e) =>
                              setRejectionReason(
                                e.target.value,
                              )
                            }
                            placeholder="Explain why this registration cannot proceed."
                            minLength={5}
                            maxLength={500}
                            disabled={
                              processingId !== null
                            }
                            required
                          />

                          <span style={{ fontSize: 12 }}>
                            {rejectionReason.length}/500
                            characters
                          </span>
                        </div>

                        {actionError && (
                          <div
                            className="wt-registration-message error"
                            role="alert"
                          >
                            {actionError}
                          </div>
                        )}

                        <div className="wt-registration-actions">
                          <button
                            type="button"
                            className="wt-registration-button secondary"
                            disabled={
                              processingId !== null
                            }
                            onClick={() => {
                              setRejectionId(null)
                              setRejectionReason('')
                              setActionError('')
                            }}
                          >
                            Cancel
                          </button>

                          <button
                            type="submit"
                            className="wt-registration-button danger"
                            disabled={
                              processingId !== null
                            }
                          >
                            {processingId ===
                            application.id
                              ? 'Rejecting...'
                              : 'Confirm rejection'}
                          </button>
                        </div>
                      </form>
                    )}
                  </>
                )}
              </article>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}