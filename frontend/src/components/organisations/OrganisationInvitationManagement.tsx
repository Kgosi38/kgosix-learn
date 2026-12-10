import {
  useCallback,
  useEffect,
  useMemo,
  useState,
  type FormEvent,
} from 'react'
import useWorkTrailConfirm from '../ui/useWorkTrailConfirm'

import {
  createInvitation,
  getInvitations,
  resendInvitation,
  cancelInvitation,
  type InvitationRole,
  type InvitationStatus,
  type UserInvitationResponse,
} from '../../services/userInvitationService'

type Props = {
  onRefreshUsers?: () => void
}

type StatusFilter = 'ALL' | InvitationStatus

const statusLabels: Record<InvitationStatus, string> = {
  PENDING: 'Pending',
  EXPIRED: 'Expired',
  ACCEPTED: 'Accepted',
  REVOKED: 'Cancelled',
}

const styles = `
.wt-invite-form {
  display: grid;
  gap: 18px;
  max-width: 640px;
}

.wt-invite-info {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px;
  border: 1px solid #dce9df;
  border-radius: 12px;
  background: #f0f7f2;
  color: #245d43;
  font-size: 13px;
  line-height: 1.7;
}

.wt-invite-info svg {
  flex-shrink: 0;
  margin-top: 3px;
}

.wt-invite-select {
  box-sizing: border-box;
  width: 100%;
  min-height: 46px;
  padding: 12px 36px 12px 14px;
  border: 1px solid #dce6df;
  border-radius: 11px;
  background: #fff;
  color: #193a2a;
  font: inherit;
  font-size: 14px;
  cursor: pointer;
  appearance: none;
  -webkit-appearance: none;
}

.wt-invite-select:focus {
  outline: none;
  border-color: #26845e;
  box-shadow: 0 0 0 3px rgba(38,132,94,.12);
}

.wt-invite-select-wrap {
  position: relative;
}

.wt-invite-select-wrap > svg {
  position: absolute;
  right: 14px;
  top: 50%;
  transform: translateY(-50%);
  pointer-events: none;
  color: #64776e;
}

.wt-invite-role-options {
  display: grid;
  grid-template-columns: repeat(2, minmax(0,1fr));
  gap: 12px;
}

.wt-invite-role {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px;
  border: 1px solid #dce6df;
  border-radius: 12px;
  background: #fff;
  color: #304b3d;
  font: inherit;
  text-align: left;
  cursor: pointer;
}

.wt-invite-role.selected {
  border-color: #26845e;
  background: #eff7f1;
  box-shadow: 0 0 0 1px #26845e;
}

.wt-invite-role strong {
  display: block;
  margin-bottom: 5px;
  font-size: 14px;
}

.wt-invite-role small {
  display: block;
  font-size: 12px;
  color: #64776e;
  line-height: 1.5;
}

.wt-invite-role svg {
  flex-shrink: 0;
  color: #296548;
}

.wt-invite-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 10px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 650;
  white-space: nowrap;
}

.wt-invite-status::before {
  content: '';
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}

.wt-invite-status.PENDING {
  background: #fff7e5;
  color: #946200;
}

.wt-invite-status.ACCEPTED {
  background: #e9f5ed;
  color: #176443;
}

.wt-invite-status.EXPIRED {
  background: #fff0ed;
  color: #a33c2f;
}

.wt-invite-status.REVOKED {
  background: #f0f2f1;
  color: #68766e;
}

.wt-invite-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.wt-invite-danger {
  color: #ad332d;
}

.wt-invite-submit {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
}

.wt-invite-note {
  font-size: 12px;
  line-height: 1.6;
  color: #64776e;
  margin-top: 14px;
}

.wt-invite-table td {
  vertical-align: middle;
  overflow-wrap: anywhere;
}

.wt-invite-name {
  font-weight: 650;
  color: #183e2e;
}

.wt-invite-email {
  font-size: 12px;
  color: #64776e;
  margin-top: 5px;
}

@media(max-width: 620px) {
  .wt-invite-role-options {
    grid-template-columns: 1fr;
  }
}
`

const cellStyle = {
  padding: '14px 12px',
  borderBottom: '1px solid #edf1ed',
}

function formatDate(value: string | null): string {
  if (!value) return 'Not available'

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) {
    return 'Not available'
  }

  return new Intl.DateTimeFormat('en-ZA', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(date)
}

function resolveStatus(
  invitation: UserInvitationResponse,
): InvitationStatus {
  if (
    invitation.status === 'PENDING' &&
    new Date(invitation.expiresAt).getTime() <= Date.now()
  ) {
    return 'EXPIRED'
  }

  return invitation.status
}

function ShieldIcon() {
  return (
    <svg
      width="22"
      height="22"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.7"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11Z" />
      <path d="m9 12 2 2 4-4" />
    </svg>
  )
}

function UserIcon({ supervisor = false }: {
  supervisor?: boolean
}) {
  return (
    <svg
      width="24"
      height="24"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.7"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <circle cx="10" cy="7" r="4" />
      <path d="M17 21v-2a4 4 0 0 0-4-4H7a4 4 0 0 0-4 4v2" />
      {supervisor && (
        <path d="m17 11 2 2 3-4" />
      )}
    </svg>
  )
}

function SendIcon() {
  return (
    <svg
      width="17"
      height="17"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="m22 2-7 20-4-9-9-4 20-7Z" />
      <path d="M22 2 11 13" />
    </svg>
  )
}

export default function OrganisationInvitationManagement({
  onRefreshUsers,
}: Props) {
  const { confirm, dialog: confirmDialog } = useWorkTrailConfirm()
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [role, setRole] =
    useState<InvitationRole>('INTERN')

  const [invitations, setInvitations] =
    useState<UserInvitationResponse[]>([])

  const [loading, setLoading] = useState(true)
  const [loaded, setLoaded] = useState(false)
  const [submitting, setSubmitting] = useState(false)

  const [actionId, setActionId] =
    useState<number | null>(null)

  const [formError, setFormError] = useState('')
  const [formSuccess, setFormSuccess] = useState('')
  const [listError, setListError] = useState('')
  const [listSuccess, setListSuccess] = useState('')

  const [search, setSearch] = useState('')

  const [statusFilter, setStatusFilter] =
    useState<StatusFilter>('ALL')

  const [clock, setClock] = useState(Date.now())

  useEffect(() => {
    const interval = window.setInterval(() => {
      setClock(Date.now())
    }, 30000)

    return () => window.clearInterval(interval)
  }, [])

  const loadInvitations = useCallback(async () => {
    setLoading(true)
    setListError('')

    try {
      const result = await getInvitations()

      setInvitations(result)
      setLoaded(true)
    } catch (err) {
      setLoaded(false)

      setListError(
        err instanceof Error
          ? err.message
          : 'Unable to load invitations.',
      )
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void loadInvitations()
  }, [loadInvitations])

  const invitationRows = useMemo(() => {
    return invitations.map((invitation) => ({
      ...invitation,
      status:
        invitation.status === 'PENDING' &&
        new Date(invitation.expiresAt).getTime() <= clock
          ? 'EXPIRED' as const
          : invitation.status,
    }))
  }, [invitations, clock])

  const filteredInvitations = useMemo(() => {
    const query = search.trim().toLowerCase()

    return invitationRows.filter((invitation) => {
      if (
        statusFilter !== 'ALL' &&
        invitation.status !== statusFilter
      ) {
        return false
      }

      return (
        !query ||
        invitation.fullName.toLowerCase().includes(query) ||
        invitation.email.toLowerCase().includes(query)
      )
    })
  }, [invitationRows, search, statusFilter])

  const counts = {
    pending: invitationRows.filter(
      (item) => item.status === 'PENDING',
    ).length,

    accepted: invitationRows.filter(
      (item) => item.status === 'ACCEPTED',
    ).length,

    expired: invitationRows.filter(
      (item) => item.status === 'EXPIRED',
    ).length,

    cancelled: invitationRows.filter(
      (item) => item.status === 'REVOKED',
    ).length,
  }

  async function handleCreate(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()

    if (submitting || actionId !== null || loading) return

    setFormError('')
    setFormSuccess('')
    setListSuccess('')

    const cleanedName = fullName.trim()
    const cleanedEmail = email.trim().toLowerCase()

    if (!cleanedName || !cleanedEmail) {
      setFormError(
        'Full name and email address are required.',
      )
      return
    }

    setSubmitting(true)

    try {
      const invitation = await createInvitation({
        fullName: cleanedName,
        email: cleanedEmail,
        role,
      })

      setFormSuccess(
        `Invitation created for ${invitation.fullName}. ` +
        `Email delivery has been requested to ${invitation.email}.`,
      )

      setFullName('')
      setEmail('')
      setRole('INTERN')

      await loadInvitations()
    } catch (err) {
      setFormError(
        err instanceof Error
          ? err.message
          : 'Unable to create invitation.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  async function handleInvitationAction(
    invitation: UserInvitationResponse,
    action: 'resend' | 'cancel',
  ) {
    if (actionId !== null || submitting || loading) {
      return
    }

    const status = resolveStatus(invitation)

    if (status !== 'PENDING' && status !== 'EXPIRED') {
      return
    }

    const confirmed = await confirm(
      action === 'resend'
        ? `Resend the invitation to ${invitation.email}? The previous link will stop working.`
        : `Cancel the invitation for ${invitation.fullName}? Their registration link will stop working.`,
      { title: action === 'resend' ? 'Resend invitation' : 'Cancel invitation', confirmLabel: action === 'resend' ? 'Resend invitation' : 'Cancel invitation', danger: action === 'cancel' },
    )
    if (!confirmed) return

    setActionId(invitation.id)
    setListError('')
    setListSuccess('')

    try {
      const updated = action === 'resend'
        ? await resendInvitation(invitation.id)
        : await cancelInvitation(invitation.id)

      setInvitations((current) =>
        current.map((item) =>
          item.id === updated.id ? updated : item,
        ),
      )

      setListSuccess(
        action === 'resend'
          ? `A new invitation was issued for ${updated.fullName}. Email delivery has been requested.`
          : `The invitation for ${updated.fullName} has been cancelled.`,
      )

      await loadInvitations()
    } catch (err) {
      setListError(
        err instanceof Error
          ? err.message
          : 'Unable to update invitation.',
      )
    } finally {
      setActionId(null)
    }
  }

  const busy =
    submitting || actionId !== null || loading

  return (
    <>
      <style>{styles}</style>

      <section className="admin-section">
        <div className="admin-section-heading">
          <h2>Invite a team member</h2>

          <p>
            Invite an intern, supervisor or HR reviewer to create
            their own secure WorkTrail account.
          </p>
        </div>

        <form
          className="wt-invite-form"
          onSubmit={(event) => void handleCreate(event)}
        >
          <div className="form-group">
            <label htmlFor="invitation-full-name">
              Full name
            </label>

            <input
              id="invitation-full-name"
              type="text"
              value={fullName}
              maxLength={150}
              placeholder="e.g. Thabo Mokoena"
              required
              disabled={busy}
              onChange={(event) =>
                setFullName(event.target.value)
              }
            />
          </div>

          <div className="form-group">
            <label htmlFor="invitation-email">
              Email address
            </label>

            <input
              id="invitation-email"
              type="email"
              value={email}
              maxLength={255}
              placeholder="name@company.co.za"
              required
              disabled={busy}
              onChange={(event) =>
                setEmail(event.target.value)
              }
            />
          </div>

          <div
            className="form-group"
            role="group"
            aria-label="Account role"
          >
            <label>Account role</label>

            <div className="wt-invite-role-options">
              <button
                type="button"
                className={
                  role === 'INTERN'
                    ? 'wt-invite-role selected'
                    : 'wt-invite-role'
                }
                aria-pressed={role === 'INTERN'}
                disabled={busy}
                onClick={() => setRole('INTERN')}
              >
                <UserIcon />

                <span>
                  <strong>Intern</strong>

                  <small>
                    Record logbook entries and track
                    internship progress.
                  </small>
                </span>
              </button>

              <button
                type="button"
                className={
                  role === 'SUPERVISOR'
                    ? 'wt-invite-role selected'
                    : 'wt-invite-role'
                }
                aria-pressed={role === 'SUPERVISOR'}
                disabled={busy}
                onClick={() => setRole('SUPERVISOR')}
              >
                <UserIcon supervisor />

                <span>
                  <strong>Supervisor</strong>

                  <small>
                    Review logbooks and monitor
                    assigned interns.
                  </small>
                </span>
              </button>

              <button
                type="button"
                className={role === 'HR' ? 'wt-invite-role selected' : 'wt-invite-role'}
                aria-pressed={role === 'HR'}
                disabled={busy}
                onClick={() => setRole('HR')}
              >
                <UserIcon supervisor />
                <span>
                  <strong>HR reviewer</strong>
                  <small>Independently verify supervisor-approved logbook entries.</small>
                </span>
              </button>
            </div>
          </div>

          <div className="wt-invite-info">
            <ShieldIcon />

            <div>
              <strong>Secure account registration</strong>

              <div>
                The recipient creates their own password
                using a secure email invitation.
                The link expires after 48 hours
                and can only be used once.
              </div>
            </div>
          </div>

          {formError && (
            <div className="wt-error" role="alert">
              {formError}
            </div>
          )}

          {formSuccess && (
            <div className="wt-success" role="status">
              {formSuccess}
            </div>
          )}

          <button
            type="submit"
            className="admin-primary-button wt-invite-submit"
            disabled={busy}
          >
            <SendIcon />

            {submitting
              ? 'Creating invitation...'
              : 'Send invitation'}
          </button>
        </form>
      </section>

      <section className="admin-section">
        <div className="admin-section-heading">
          <h2>Manage invitations</h2>

          <p>
            Track invitations, resend expired links
            and cancel outstanding registrations.
          </p>
        </div>

        <div className="wt-stat-grid">
          {([
            ['Pending', counts.pending],
            ['Accepted', counts.accepted],
            ['Expired', counts.expired],
            ['Cancelled', counts.cancelled],
          ] as const).map(([label, count]) => (
            <div
              className="wt-stat-card"
              key={label}
            >
              <span className="wt-stat-label">
                {label}
              </span>

              <strong className="wt-stat-value">
                {loading ? '…' : loaded ? count : '—'}
              </strong>
            </div>
          ))}
        </div>

        <div className="wt-user-toolbar">
          <div className="form-group wt-search">
            <label htmlFor="invitation-search">
              Search invitations
            </label>

            <input
              id="invitation-search"
              type="search"
              value={search}
              placeholder="Search name or email"
              onChange={(event) =>
                setSearch(event.target.value)
              }
            />
          </div>

          <div className="form-group">
            <label htmlFor="invitation-status">
              Invitation status
            </label>

            <div className="wt-invite-select-wrap">
              <select
                id="invitation-status"
                className="wt-invite-select"
                value={statusFilter}
                onChange={(event) =>
                  setStatusFilter(
                    event.target.value as StatusFilter,
                  )
                }
              >
                <option value="ALL">
                  All statuses
                </option>

                <option value="PENDING">
                  Pending
                </option>

                <option value="ACCEPTED">
                  Accepted
                </option>

                <option value="EXPIRED">
                  Expired
                </option>

                <option value="REVOKED">
                  Cancelled
                </option>
              </select>

              <svg
                width="17"
                height="17"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                aria-hidden="true"
              >
                <path d="m6 9 6 6 6-6" />
              </svg>
            </div>
          </div>

          <button
            type="button"
            className="admin-primary-button"
            disabled={busy}
            onClick={() => {
              setListSuccess('')
              void loadInvitations()
              onRefreshUsers?.()
            }}
          >
            {loading ? 'Loading...' : 'Refresh'}
          </button>
        </div>

        {listError && (
          <p className="wt-error" role="alert">
            {listError}
          </p>
        )}

        {listSuccess && (
          <p className="wt-success" role="status">
            {listSuccess}
          </p>
        )}

        {loading ? (
          <p role="status">Loading invitations...</p>
        ) : !loaded ? (
          <div className="wt-empty">
            Unable to load invitations.
            Please try refreshing.
          </div>
        ) : filteredInvitations.length === 0 ? (
          <div className="wt-empty">
            {invitations.length === 0
              ? 'No invitations have been created yet.'
              : 'No invitations match your filters.'}
          </div>
        ) : (
          <div className="wt-table-wrap">
            <table className="wt-invite-table">
              <thead>
                <tr>
                  {[
                    'Recipient',
                    'Role',
                    'Status',
                    'Expires',
                    'Actions',
                  ].map((heading) => (
                    <th
                      key={heading}
                      style={cellStyle}
                    >
                      {heading}
                    </th>
                  ))}
                </tr>
              </thead>

              <tbody>
                {filteredInvitations.map((invitation) => {
                  const actionable =
                    invitation.status === 'PENDING' ||
                    invitation.status === 'EXPIRED'

                  const cooldownEnd =
                    new Date(invitation.lastSentAt)
                      .getTime() + 5 * 60 * 1000

                  const cooldownActive =
                    clock < cooldownEnd

                  return (
                    <tr key={invitation.id}>
                      <td style={cellStyle}>
                        <div className="wt-invite-name">
                          {invitation.fullName}
                        </div>

                        <div className="wt-invite-email">
                          {invitation.email}
                        </div>
                      </td>

                      <td style={cellStyle}>
                        {invitation.role === 'INTERN'
                          ? 'Intern'
                          : invitation.role === 'HR'
                            ? 'HR reviewer'
                            : 'Supervisor'}
                      </td>

                      <td style={cellStyle}>
                        <span
                          className={
                            `wt-invite-status ${invitation.status}`
                          }
                        >
                          {statusLabels[invitation.status]}
                        </span>
                      </td>

                      <td style={cellStyle}>
                        {actionable
                          ? formatDate(invitation.expiresAt)
                          : 'Not applicable'}
                      </td>

                      <td style={cellStyle}>
                        {actionable ? (
                          <div className="wt-invite-actions">
                            <button
                              type="button"
                              className="wt-action"
                              disabled={
                                busy || cooldownActive
                              }
                              title={
                                cooldownActive
                                  ? 'Wait five minutes before resending.'
                                  : 'Issue a new invitation link'
                              }
                              onClick={() =>
                                void handleInvitationAction(
                                  invitation,
                                  'resend',
                                )
                              }
                            >
                              {actionId === invitation.id
                                ? 'Updating...'
                                : cooldownActive
                                  ? 'Resend (wait)'
                                  : 'Resend'}
                            </button>

                            <button
                              type="button"
                              className="wt-action wt-invite-danger"
                              disabled={busy}
                              onClick={() =>
                                void handleInvitationAction(
                                  invitation,
                                  'cancel',
                                )
                              }
                            >
                              Cancel
                            </button>
                          </div>
                        ) : (
                          <span
                            style={{
                              fontSize: 12,
                              color: '#64776e',
                            }}
                          >
                            {invitation.status === 'ACCEPTED'
                              ? 'Account created'
                              : 'Invitation closed'}
                          </span>
                        )}
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}

        <p className="wt-invite-note">
          Accepted invitations create organisation
          user accounts. Refresh this page to see
          recent registrations. Resending an invitation
          invalidates the previous link.
        </p>

        {loaded && (
          <p className="wt-invite-note">
            Showing {filteredInvitations.length} of{' '}
            {invitations.length} invitations.
          </p>
        )}
      </section>
      {confirmDialog}
    </>
  )
}