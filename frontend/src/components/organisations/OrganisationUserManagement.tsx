import {
  useCallback,
  useEffect,
  useMemo,
  useState,
  type FormEvent,
} from 'react'
import useWorkTrailConfirm from '../ui/useWorkTrailConfirm'

import OrganisationInvitationManagement
  from './OrganisationInvitationManagement'

import {
  getOrganisationUsers,
  updateOrganisationUser,
  updateOrganisationUserStatus,
  type OrganisationUserDetails,
  type OrganisationUserRole,
} from '../../services/organisationUserService'

type Props = {
  onUserCreated?: () => void
}

type RoleFilter = 'ALL' | OrganisationUserRole
type StatusFilter = 'ALL' | 'ACTIVE' | 'INACTIVE'

const styles = `
.wt-users {
  display: grid;
  gap: 24px;
  color: #172a23;
}

.wt-users .admin-section {
  min-width: 0;
}

.wt-users .admin-section-heading h2 {
  letter-spacing: -.035em;
}

.wt-stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(155px, 1fr));
  gap: 14px;
  margin-top: 22px;
}

.wt-stat-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  justify-content: space-between;
  min-height: 122px;
  padding: 20px;
  border: 1px solid #e5ece8;
  border-radius: 15px;
  background: #fff;
  box-shadow: 0 2px 9px rgba(15,60,40,.025);
  gap: 18px;
}

.wt-stat-label {
  display: block;
  font-size: 13px;
  line-height: 1.4;
  font-weight: 600;
  color: #64776e;
}

.wt-stat-value {
  display: block;
  font-size: 30px;
  line-height: 1;
  font-weight: 750;
  letter-spacing: -.045em;
  color: #183e2e;
  font-variant-numeric: tabular-nums;
}

.wt-users .form-group {
  min-width: 0;
}

.wt-users .form-group > label {
  display: block;
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 650;
  color: #304b3d;
}

.wt-users .form-group > input,
.wt-users .form-group > select {
  box-sizing: border-box;
  width: 100%;
  min-height: 46px;
  padding: 11px 14px;
  border: 1px solid #dce6df;
  border-radius: 11px;
  background: #fff;
  color: #193a2a;
  font: inherit;
  transition: border-color .15s, box-shadow .15s;
}

.wt-users .form-group > input:focus,
.wt-users .form-group > select:focus {
  outline: none;
  border-color: #26845e;
  box-shadow: 0 0 0 3px rgba(38,132,94,.12);
}

.wt-users .form-group > input[readonly] {
  background: #f4f7f5;
  color: #64776e;
  cursor: not-allowed;
}

.wt-select-wrap {
  position: relative;
}

.wt-select-wrap select {
  box-sizing: border-box;
  width: 100%;
  min-height: 46px;
  padding: 11px 36px 11px 14px;
  border: 1px solid #dce6df;
  border-radius: 11px;
  background: #fff;
  color: #193a2a;
  font: inherit;
  appearance: none;
  -webkit-appearance: none;
  cursor: pointer;
}

.wt-select-wrap select:focus {
  outline: none;
  border-color: #26845e;
  box-shadow: 0 0 0 3px rgba(38,132,94,.12);
}

.wt-select-wrap > svg {
  position: absolute;
  top: 50%;
  right: 14px;
  transform: translateY(-50%);
  pointer-events: none;
  color: #64776e;
}

.wt-user-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 12px;
  margin: 20px 0;
}

.wt-user-toolbar .form-group {
  flex: 1 1 170px;
}

.wt-user-toolbar .wt-search {
  flex: 2 1 230px;
}

.wt-table-wrap {
  width: 100%;
  overflow-x: auto;
  border: 1px solid #e6eee8;
  border-radius: 13px;
}

.wt-users table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
}

.wt-users th {
  background: #f8fbf9;
  color: #65766d;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.wt-users td {
  font-size: 13px;
  overflow-wrap: anywhere;
}

.wt-users tbody tr:hover {
  background: #fbfdfb;
}

.wt-action {
  border: 1px solid #dce8df;
  background: white;
  color: #245d43;
  border-radius: 8px;
  padding: 8px 12px;
  font: inherit;
  font-size: 12px;
  font-weight: 650;
  cursor: pointer;
}

.wt-action:hover:not(:disabled) {
  background: #f1f8f3;
}

.wt-action:disabled {
  opacity: .55;
  cursor: not-allowed;
}

.wt-error {
  padding: 14px 16px;
  border-radius: 11px;
  background: #fff5f4;
  border: 1px solid #f4d4d0;
  color: #ad332d;
  font-size: 13px;
  line-height: 1.5;
}

.wt-success {
  padding: 12px 15px;
  border-radius: 10px;
  background: #eff8f1;
  color: #176343;
  font-size: 13px;
}

.wt-empty {
  padding: 24px;
  text-align: center;
  color: #65776c;
  border: 1px dashed #dce8df;
  border-radius: 12px;
  background: #fcfdfc;
}

.wt-user-role {
  display: inline-block;
  padding: 6px 10px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 700;
}

.wt-user-role.INTERN {
  background: #e8f1e9;
  color: #27563e;
}

.wt-user-role.HR {
  background: #eef2ff;
  color: #3730a3;
}

.wt-user-role.SUPERVISOR {
  background: #eaf0fa;
  color: #31558b;
}

.wt-account-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-weight: 700;
  font-size: 12px;
}

.wt-account-status::before {
  content: '';
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: currentColor;
}

.wt-account-status.active {
  color: #15803d;
}

.wt-account-status.inactive {
  color: #b45309;
}

.wt-security-note {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 14px;
  border: 1px solid #dce9df;
  border-radius: 10px;
  background: #f0f7f2;
  color: #245d43;
  font-size: 12px;
  line-height: 1.7;
}

.wt-security-note svg {
  flex-shrink: 0;
}

@media (max-width: 620px) {
  .wt-stat-grid {
    grid-template-columns: repeat(2,minmax(0,1fr));
  }

  .wt-stat-card {
    min-height: 105px;
    padding: 16px;
  }

  .wt-stat-value {
    font-size: 26px;
  }
}
`

const cellStyle = {
  padding: '14px 12px',
  borderBottom: '1px solid #edf1ed',
}

type SelectOption<T extends string> = {
  value: T
  label: string
}

function FilterSelect<T extends string>({
  id,
  value,
  options,
  onChange,
}: {
  id: string
  value: T
  options: SelectOption<T>[]
  onChange: (value: T) => void
}) {
  return (
    <div className="wt-select-wrap">
      <select
        id={id}
        value={value}
        onChange={(event) =>
          onChange(event.target.value as T)
        }
      >
        {options.map((option) => (
          <option
            key={option.value}
            value={option.value}
          >
            {option.label}
          </option>
        ))}
      </select>

      <svg
        width="17"
        height="17"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
        aria-hidden="true"
      >
        <path d="m6 9 6 6 6-6" />
      </svg>
    </div>
  )
}

function ShieldIcon() {
  return (
    <svg
      width="20"
      height="20"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11Z" />
      <path d="m9 12 2 2 4-4" />
    </svg>
  )
}

export default function OrganisationUserManagement({
  onUserCreated,
}: Props) {
  const { confirm, dialog: confirmDialog } = useWorkTrailConfirm()
  const [users, setUsers] =
    useState<OrganisationUserDetails[]>([])

  const [loadingUsers, setLoadingUsers] =
    useState(true)

  const [usersLoaded, setUsersLoaded] =
    useState(false)

  const [usersError, setUsersError] =
    useState('')

  const [directoryMessage, setDirectoryMessage] =
    useState('')

  const [search, setSearch] =
    useState('')

  const [roleFilter, setRoleFilter] =
    useState<RoleFilter>('ALL')

  const [statusFilter, setStatusFilter] =
    useState<StatusFilter>('ALL')

  const [editingUser, setEditingUser] =
    useState<OrganisationUserDetails | null>(null)

  const [editName, setEditName] =
    useState('')

  const [savingEdit, setSavingEdit] =
    useState(false)

  const [editError, setEditError] =
    useState('')

  const [changingStatusId, setChangingStatusId] =
    useState<number | null>(null)

  const loadUsers = useCallback(async () => {
    setLoadingUsers(true)
    setUsersError('')

    try {
      const result = await getOrganisationUsers()

      setUsers(result)
      setUsersLoaded(true)
    } catch (err) {
      setUsersLoaded(false)

      setUsersError(
        err instanceof Error
          ? err.message
          : 'Unable to load organisation users.',
      )
    } finally {
      setLoadingUsers(false)
    }
  }, [])

  useEffect(() => {
    void loadUsers()
  }, [loadUsers])

  function refreshUsers() {
    setDirectoryMessage('')
    void loadUsers()
    onUserCreated?.()
  }

  const filteredUsers = useMemo(() => {
    const query = search.trim().toLowerCase()

    return users
      .filter((user) => {
        if (
          roleFilter !== 'ALL' &&
          user.role !== roleFilter
        ) {
          return false
        }

        if (
          statusFilter === 'ACTIVE' &&
          !user.enabled
        ) {
          return false
        }

        if (
          statusFilter === 'INACTIVE' &&
          user.enabled
        ) {
          return false
        }

        return (
          !query ||
          user.fullName.toLowerCase().includes(query) ||
          user.email.toLowerCase().includes(query) ||
          String(user.id).includes(query)
        )
      })
      .sort((a, b) =>
        a.fullName.localeCompare(b.fullName),
      )
  }, [users, search, roleFilter, statusFilter])

  const internCount = users.filter(
    (user) => user.role === 'INTERN',
  ).length

  const supervisorCount = users.filter(
    (user) => user.role === 'SUPERVISOR',
  ).length

  const hrCount = users.filter(
    (user) => user.role === 'HR',
  ).length

  const activeCount = users.filter(
    (user) => user.enabled,
  ).length

  const inactiveCount =
    users.length - activeCount

  const accountActionBusy =
    savingEdit ||
    changingStatusId !== null ||
    loadingUsers

  function updateLocalUser(
    updatedUser: OrganisationUserDetails,
  ) {
    setUsers((current) =>
      current.map((user) =>
        user.id === updatedUser.id
          ? updatedUser
          : user,
      ),
    )
  }

  function startEditing(
    user: OrganisationUserDetails,
  ) {
    if (accountActionBusy) return

    setEditingUser(user)
    setEditName(user.fullName)
    setEditError('')
    setDirectoryMessage('')
  }

  function cancelEditing() {
    if (savingEdit) return

    setEditingUser(null)
    setEditName('')
    setEditError('')
  }

  async function handleSaveEdit(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()

    if (!editingUser || accountActionBusy) {
      return
    }

    const cleanedName = editName.trim()

    if (!cleanedName) {
      setEditError('Full name is required.')
      return
    }

    setSavingEdit(true)
    setEditError('')
    setDirectoryMessage('')

    try {
      const updated =
        await updateOrganisationUser(
          editingUser.id,
          {
            fullName: cleanedName,
            email: editingUser.email,
          },
        )

      updateLocalUser(updated)

      setEditingUser(null)
      setEditName('')

      setDirectoryMessage(
        `${updated.fullName}'s account was updated successfully.`,
      )

      onUserCreated?.()
    } catch (err) {
      setEditError(
        err instanceof Error
          ? err.message
          : 'Unable to update user.',
      )
    } finally {
      setSavingEdit(false)
    }
  }

  async function handleStatusChange(
    user: OrganisationUserDetails,
  ) {
    if (accountActionBusy) return

    const action = user.enabled
      ? 'deactivate'
      : 'activate'

    const confirmed = await confirm(
      `Are you sure you want to ${action} ${user.fullName}'s account?`,
      { title: `${action === 'deactivate' ? 'Deactivate' : 'Activate'} account`, confirmLabel: action === 'deactivate' ? 'Deactivate account' : 'Activate account', danger: action === 'deactivate' },
    )
    if (!confirmed) return

    setChangingStatusId(user.id)
    setDirectoryMessage('')
    setUsersError('')

    try {
      const updated =
        await updateOrganisationUserStatus(
          user.id,
          {
            enabled: !user.enabled,
          },
        )

      updateLocalUser(updated)

      if (editingUser?.id === updated.id) {
        setEditingUser(updated)
      }

      setDirectoryMessage(
        `${updated.fullName}'s account is now ${
          updated.enabled ? 'active' : 'inactive'
        }.`,
      )

      onUserCreated?.()
    } catch (err) {
      setUsersError(
        err instanceof Error
          ? err.message
          : 'Unable to update account status.',
      )
    } finally {
      setChangingStatusId(null)
    }
  }

  return (
    <div className="wt-users">
      <style>{styles}</style>

      {/* Organisation overview */}

      <section className="admin-section">
        <div className="admin-section-heading">
          <h2>Manage organisation users</h2>

          <p>
            Invite and manage interns, supervisors
            and HR reviewers within your organisation.
          </p>
        </div>

        <div className="wt-stat-grid">
          {([
            ['Total users', users.length],
            ['Interns', internCount],
            ['Supervisors', supervisorCount],
            ['HR reviewers', hrCount],
            ['Active', activeCount],
            ['Inactive', inactiveCount],
          ] as const).map(([label, count]) => (
            <div
              className="wt-stat-card"
              key={label}
            >
              <span className="wt-stat-label">
                {label}
              </span>

              <strong className="wt-stat-value">
                {loadingUsers
                  ? '…'
                  : usersLoaded
                    ? count
                    : '—'}
              </strong>
            </div>
          ))}
        </div>
      </section>

      {/* Secure email invitations */}

      <OrganisationInvitationManagement
        onRefreshUsers={refreshUsers}
      />

      {/* Organisation user directory */}

      <section className="admin-section">
        <div className="admin-section-heading">
          <h2>Organisation user directory</h2>

          <p>
            Search registered accounts, update
            user names and manage account access.
          </p>
        </div>

        <div className="wt-user-toolbar">
          <div className="form-group wt-search">
            <label htmlFor="organisation-user-search">
              Search users
            </label>

            <input
              id="organisation-user-search"
              type="search"
              value={search}
              placeholder="Name, email or ID"
              onChange={(event) =>
                setSearch(event.target.value)
              }
            />
          </div>

          <div className="form-group">
            <label htmlFor="organisation-role-filter">
              Role
            </label>

            <FilterSelect<RoleFilter>
              id="organisation-role-filter"
              value={roleFilter}
              onChange={setRoleFilter}
              options={[
                {
                  value: 'ALL',
                  label: 'All roles',
                },
                {
                  value: 'INTERN',
                  label: 'Interns',
                },
                {
                  value: 'SUPERVISOR',
                  label: 'Supervisors',
                },
                {
                  value: 'HR',
                  label: 'HR reviewers',
                },
              ]}
            />
          </div>

          <div className="form-group">
            <label htmlFor="organisation-status-filter">
              Status
            </label>

            <FilterSelect<StatusFilter>
              id="organisation-status-filter"
              value={statusFilter}
              onChange={setStatusFilter}
              options={[
                {
                  value: 'ALL',
                  label: 'All statuses',
                },
                {
                  value: 'ACTIVE',
                  label: 'Active',
                },
                {
                  value: 'INACTIVE',
                  label: 'Inactive',
                },
              ]}
            />
          </div>

          <button
            type="button"
            className="admin-primary-button"
            disabled={accountActionBusy}
            onClick={refreshUsers}
          >
            {loadingUsers
              ? 'Loading...'
              : 'Refresh'}
          </button>
        </div>

        {usersError && (
          <p
            role="alert"
            className="wt-error"
          >
            {usersError}
          </p>
        )}

        {directoryMessage && (
          <p
            role="status"
            className="wt-success"
          >
            {directoryMessage}
          </p>
        )}

        {loadingUsers ? (
          <p role="status">
            Loading organisation users...
          </p>
        ) : !usersLoaded ? (
          <div className="wt-empty">
            Unable to load the directory.
            Please try refreshing.
          </div>
        ) : filteredUsers.length === 0 ? (
          <div className="wt-empty">
            {users.length === 0
              ? 'No registered organisation users found.'
              : 'No users match your search or filters.'}
          </div>
        ) : (
          <div className="wt-table-wrap">
            <table>
              <thead>
                <tr>
                  {[
                    'Name',
                    'Email',
                    'Role',
                    'Status',
                    'User ID',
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
                {filteredUsers.map((user) => (
                  <tr key={user.id}>
                    <td
                      style={{
                        ...cellStyle,
                        fontWeight: 600,
                      }}
                    >
                      {user.fullName}
                    </td>

                    <td style={cellStyle}>
                      {user.email}
                    </td>

                    <td style={cellStyle}>
                      <span
                        className={
                          `wt-user-role ${user.role}`
                        }
                      >
                        {user.role === 'INTERN' ? 'Intern' : user.role === 'HR' ? 'HR reviewer' : 'Supervisor'}
                      </span>
                    </td>

                    <td style={cellStyle}>
                      <span
                        className={
                          user.enabled
                            ? 'wt-account-status active'
                            : 'wt-account-status inactive'
                        }
                      >
                        {user.enabled
                          ? 'Active'
                          : 'Inactive'}
                      </span>
                    </td>

                    <td style={cellStyle}>
                      {user.id}
                    </td>

                    <td style={cellStyle}>
                      <div
                        style={{
                          display: 'flex',
                          flexWrap: 'wrap',
                          gap: 8,
                        }}
                      >
                        <button
                          type="button"
                          className="wt-action"
                          disabled={accountActionBusy}
                          onClick={() =>
                            startEditing(user)
                          }
                        >
                          Edit
                        </button>

                        <button
                          type="button"
                          className="wt-action"
                          disabled={accountActionBusy}
                          style={{
                            color: user.enabled
                              ? '#b45309'
                              : '#15803d',
                          }}
                          onClick={() =>
                            void handleStatusChange(user)
                          }
                        >
                          {changingStatusId === user.id
                            ? 'Updating...'
                            : user.enabled
                              ? 'Deactivate'
                              : 'Activate'}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <p
          style={{
            marginTop: 16,
            fontSize: 12,
            color: '#64748b',
          }}
        >
          {usersLoaded && !loadingUsers
            ? `Showing ${filteredUsers.length} of ${users.length} organisation users.`
            : 'Directory data unavailable.'}
        </p>
      </section>

      {/* Edit existing user */}

      {editingUser && (
        <section className="admin-section">
          <div className="admin-section-heading">
            <h2>Edit user</h2>

            <p>
              Update the full name for{' '}
              {editingUser.fullName}.
            </p>
          </div>

          <form
            onSubmit={(event) =>
              void handleSaveEdit(event)
            }
            style={{
              display: 'grid',
              gap: 16,
              maxWidth: 640,
            }}
          >
            <div className="form-group">
              <label htmlFor="edit-user-name">
                Full name
              </label>

              <input
                id="edit-user-name"
                type="text"
                value={editName}
                maxLength={150}
                required
                disabled={accountActionBusy}
                onChange={(event) =>
                  setEditName(event.target.value)
                }
              />
            </div>

            <div className="form-group">
              <label htmlFor="edit-user-email">
                Email address
              </label>

              <input
                id="edit-user-email"
                type="email"
                value={editingUser.email}
                aria-describedby="email-security-note"
                readOnly
              />
            </div>

            <div
              id="email-security-note"
              className="wt-security-note"
            >
              <ShieldIcon />

              <div>
                <strong>Account security</strong>

                <div>
                  Email addresses cannot be edited
                  through this interface.
                  Users manage their own passwords
                  and account recovery.
                </div>
              </div>
            </div>

            {editError && (
              <p
                role="alert"
                className="wt-error"
              >
                {editError}
              </p>
            )}

            <div
              style={{
                display: 'flex',
                flexWrap: 'wrap',
                gap: 12,
              }}
            >
              <button
                type="submit"
                className="admin-primary-button"
                disabled={accountActionBusy}
              >
                {savingEdit
                  ? 'Saving changes...'
                  : 'Save changes'}
              </button>

              <button
                type="button"
                className="wt-action"
                disabled={savingEdit}
                onClick={cancelEditing}
              >
                Cancel
              </button>
            </div>
          </form>
        </section>
      )}
      {confirmDialog}
    </div>
  )
}