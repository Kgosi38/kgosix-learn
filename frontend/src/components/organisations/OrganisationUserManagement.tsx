
import {
  useCallback,
  useEffect,
  useMemo,
  useState,
  type FormEvent,
} from 'react'

import {
  createOrganisationUser,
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

const cellStyle = {
  padding: '14px 12px',
  borderBottom: '1px solid #edf1ed',
}

export default function OrganisationUserManagement({
  onUserCreated,
}: Props) {
  // Registration
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [role, setRole] =
    useState<OrganisationUserRole>('INTERN')

  const [showPassword, setShowPassword] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  // Directory
  const [users, setUsers] =
    useState<OrganisationUserDetails[]>([])
  const [loadingUsers, setLoadingUsers] = useState(true)
  const [usersError, setUsersError] = useState('')
  const [directoryMessage, setDirectoryMessage] = useState('')

  const [search, setSearch] = useState('')
  const [roleFilter, setRoleFilter] =
    useState<RoleFilter>('ALL')
  const [statusFilter, setStatusFilter] =
    useState<StatusFilter>('ALL')

  // Editing
  const [editingUser, setEditingUser] =
    useState<OrganisationUserDetails | null>(null)
  const [editName, setEditName] = useState('')
  const [editEmail, setEditEmail] = useState('')
  const [savingEdit, setSavingEdit] = useState(false)
  const [editError, setEditError] = useState('')

  // Account status
  const [changingStatusId, setChangingStatusId] =
    useState<number | null>(null)

  const loadUsers = useCallback(async () => {
    setLoadingUsers(true)
    setUsersError('')

    try {
      const result = await getOrganisationUsers()
      setUsers(result)
    } catch (err) {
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

  const activeCount = users.filter(
    (user) => user.enabled,
  ).length

  const inactiveCount = users.length - activeCount

  function updateLocalUser(
    updatedUser: OrganisationUserDetails,
  ) {
    setUsers((current) =>
      current.map((user) =>
        user.id === updatedUser.id ? updatedUser : user,
      ),
    )
  }

  async function handleSubmit(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()
    if (submitting) return

    setError('')
    setSuccess('')
    setDirectoryMessage('')

    if (!fullName.trim() || !email.trim()) {
      setError('Full name and email address are required.')
      return
    }

    if (password.length < 12 || password.length > 72) {
      setError(
        'Password must contain between 12 and 72 characters.',
      )
      return
    }

    setSubmitting(true)

    try {
      const created = await createOrganisationUser({
        fullName,
        email,
        password,
        role,
      })

      setSuccess(
        `${created.fullName} was registered successfully.`,
      )

      setFullName('')
      setEmail('')
      setPassword('')
      setRole('INTERN')
      setShowPassword(false)

      onUserCreated?.()
      await loadUsers()
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to register user.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  function startEditing(user: OrganisationUserDetails) {
    setEditingUser(user)
    setEditName(user.fullName)
    setEditEmail(user.email)
    setEditError('')
    setDirectoryMessage('')
  }

  function cancelEditing() {
    if (savingEdit) return

    setEditingUser(null)
    setEditName('')
    setEditEmail('')
    setEditError('')
  }

  async function handleSaveEdit(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault()

    if (!editingUser || savingEdit) return

    setSavingEdit(true)
    setEditError('')
    setDirectoryMessage('')

    try {
      const updated = await updateOrganisationUser(
        editingUser.id,
        {
          fullName: editName,
          email: editEmail,
        },
      )

      updateLocalUser(updated)
      setEditingUser(null)
      setDirectoryMessage(
        `${updated.fullName}'s account was updated successfully.`,
      )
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
    if (changingStatusId !== null) return

    const action = user.enabled ? 'deactivate' : 'activate'

    const confirmed = window.confirm(
      `Are you sure you want to ${action} ${user.fullName}'s account?`,
    )

    if (!confirmed) return

    setChangingStatusId(user.id)
    setDirectoryMessage('')
    setUsersError('')

    try {
      const updated = await updateOrganisationUserStatus(
        user.id,
        { enabled: !user.enabled },
      )

      updateLocalUser(updated)

      setDirectoryMessage(
        `${updated.fullName}'s account is now ${
          updated.enabled ? 'active' : 'inactive'
        }.`,
      )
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
    <div style={{ display: 'grid', gap: 24 }}>
      {/* Overview */}
      <section className="admin-section">
        <div className="admin-section-heading">
          <h2>Manage organisation users</h2>
          <p>
            Register, view and manage interns and supervisors
            within your organisation.
          </p>
        </div>

        <div
          style={{
            display: 'grid',
            gridTemplateColumns:
              'repeat(auto-fit, minmax(150px, 1fr))',
            gap: 16,
            marginTop: 20,
          }}
        >
          {[
            ['Total users', users.length],
            ['Interns', internCount],
            ['Supervisors', supervisorCount],
            ['Active', activeCount],
            ['Inactive', inactiveCount],
          ].map(([label, count]) => (
            <div
              className="admin-stat-card"
              key={label}
            >
              <span>{label}</span>
              <strong>
                {loadingUsers ? '...' : count}
              </strong>
            </div>
          ))}
        </div>
      </section>

      {/* Registration */}
      <section className="admin-section">
        <div className="admin-section-heading">
          <h2>Register organisation user</h2>
          <p>
            Create an intern or supervisor account.
            New accounts are assigned to your organisation.
          </p>
        </div>

        <form
          onSubmit={(event) => void handleSubmit(event)}
          style={{
            display: 'grid',
            gap: 16,
            maxWidth: 640,
          }}
        >
          <div className="form-group">
            <label htmlFor="organisation-user-name">
              Full name
            </label>
            <input
              id="organisation-user-name"
              type="text"
              value={fullName}
              maxLength={150}
              autoComplete="name"
              required
              disabled={submitting}
              placeholder="e.g. Thabo Mokoena"
              onChange={(event) =>
                setFullName(event.target.value)
              }
            />
          </div>

          <div className="form-group">
            <label htmlFor="organisation-user-email">
              Email address
            </label>
            <input
              id="organisation-user-email"
              type="email"
              value={email}
              maxLength={255}
              required
              disabled={submitting}
              placeholder="name@company.co.za"
              onChange={(event) =>
                setEmail(event.target.value)
              }
            />
          </div>

          <div className="form-group">
            <label htmlFor="organisation-user-role">
              Account role
            </label>
            <select
              id="organisation-user-role"
              value={role}
              required
              disabled={submitting}
              onChange={(event) =>
                setRole(
                  event.target.value as OrganisationUserRole,
                )
              }
            >
              <option value="INTERN">Intern</option>
              <option value="SUPERVISOR">
                Supervisor
              </option>
            </select>
          </div>

          <div className="form-group">
            <label htmlFor="organisation-user-password">
              Initial password
            </label>

            <div className="password-wrapper">
              <input
                id="organisation-user-password"
                type={showPassword ? 'text' : 'password'}
                value={password}
                minLength={12}
                maxLength={72}
                autoComplete="new-password"
                required
                disabled={submitting}
                placeholder="Minimum 12 characters"
                onChange={(event) =>
                  setPassword(event.target.value)
                }
              />

              <button
                type="button"
                className="password-toggle"
                disabled={submitting}
                onClick={() =>
                  setShowPassword((value) => !value)
                }
                aria-label={
                  showPassword
                    ? 'Hide password'
                    : 'Show password'
                }
              >
                {showPassword ? 'Hide' : 'Show'}
              </button>
            </div>

            <p
              style={{
                fontSize: 13,
                color: '#64748b',
                marginTop: 8,
              }}
            >
              Use a unique password containing 12 to 72
              characters.
            </p>
          </div>

          {error && (
            <p role="alert" style={{ color: '#dc2626' }}>
              {error}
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
            disabled={submitting}
          >
            {submitting
              ? 'Registering user...'
              : 'Register user'}
          </button>
        </form>
      </section>

      {/* Directory */}
      <section className="admin-section">
        <div className="admin-section-heading">
          <h2>Organisation user directory</h2>
          <p>
            Search accounts, edit user information and
            manage account access.
          </p>
        </div>

        <div
          style={{
            display: 'flex',
            flexWrap: 'wrap',
            alignItems: 'end',
            gap: 12,
            marginBottom: 20,
          }}
        >
          <div
            className="form-group"
            style={{ flex: '1 1 220px' }}
          >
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

          <div
            className="form-group"
            style={{ flex: '1 1 150px' }}
          >
            <label htmlFor="organisation-role-filter">
              Role
            </label>
            <select
              id="organisation-role-filter"
              value={roleFilter}
              onChange={(event) =>
                setRoleFilter(
                  event.target.value as RoleFilter,
                )
              }
            >
              <option value="ALL">All roles</option>
              <option value="INTERN">Interns</option>
              <option value="SUPERVISOR">
                Supervisors
              </option>
            </select>
          </div>

          <div
            className="form-group"
            style={{ flex: '1 1 150px' }}
          >
            <label htmlFor="organisation-status-filter">
              Status
            </label>
            <select
              id="organisation-status-filter"
              value={statusFilter}
              onChange={(event) =>
                setStatusFilter(
                  event.target.value as StatusFilter,
                )
              }
            >
              <option value="ALL">All statuses</option>
              <option value="ACTIVE">Active</option>
              <option value="INACTIVE">Inactive</option>
            </select>
          </div>

          <button
            type="button"
            className="admin-primary-button"
            disabled={loadingUsers}
            onClick={() => {
              setDirectoryMessage('')
              void loadUsers()
            }}
          >
            {loadingUsers ? 'Loading...' : 'Refresh'}
          </button>
        </div>

        {usersError && (
          <p role="alert" style={{ color: '#dc2626' }}>
            {usersError}
          </p>
        )}

        {directoryMessage && (
          <p role="status" style={{ color: '#15803d' }}>
            {directoryMessage}
          </p>
        )}

        {loadingUsers ? (
          <p role="status">Loading organisation users...</p>
        ) : filteredUsers.length === 0 ? (
          <p style={{ padding: '20px 0', color: '#64748b' }}>
            {users.length === 0
              ? 'No organisation users found.'
              : 'No users match your search or filters.'}
          </p>
        ) : (
          <div style={{ overflowX: 'auto' }}>
            <table
              style={{
                width: '100%',
                borderCollapse: 'collapse',
                textAlign: 'left',
              }}
            >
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
                        style={{
                          display: 'inline-block',
                          padding: '6px 10px',
                          borderRadius: 20,
                          background:
                            user.role === 'INTERN'
                              ? '#e8f1e9'
                              : '#eaf0fa',
                          color:
                            user.role === 'INTERN'
                              ? '#27563e'
                              : '#31558b',
                          fontSize: 12,
                          fontWeight: 700,
                        }}
                      >
                        {user.role === 'INTERN'
                          ? 'Intern'
                          : 'Supervisor'}
                      </span>
                    </td>

                    <td style={cellStyle}>
                      <span
                        style={{
                          color: user.enabled
                            ? '#15803d'
                            : '#b45309',
                          fontWeight: 700,
                        }}
                      >
                        {user.enabled ? 'Active' : 'Inactive'}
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
                          disabled={changingStatusId !== null}
                          onClick={() => startEditing(user)}
                        >
                          Edit
                        </button>

                        <button
                          type="button"
                          disabled={changingStatusId !== null}
                          onClick={() =>
                            void handleStatusChange(user)
                          }
                          style={{
                            color: user.enabled
                              ? '#b45309'
                              : '#15803d',
                          }}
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
          Showing {filteredUsers.length} of {users.length}
          {' '}organisation users.
        </p>
      </section>

      {/* Edit user */}
      {editingUser && (
        <section className="admin-section">
          <div className="admin-section-heading">
            <h2>Edit user</h2>
            <p>
              Update the name and email address for
              {` ${editingUser.fullName}`}.
            </p>
          </div>

          <form
            onSubmit={(event) => void handleSaveEdit(event)}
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
                disabled={savingEdit}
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
                value={editEmail}
                maxLength={255}
                required
                disabled={savingEdit}
                onChange={(event) =>
                  setEditEmail(event.target.value)
                }
              />
            </div>

            {editError && (
              <p role="alert" style={{ color: '#dc2626' }}>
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
                disabled={savingEdit}
              >
                {savingEdit
                  ? 'Saving changes...'
                  : 'Save changes'}
              </button>

              <button
                type="button"
                disabled={savingEdit}
                onClick={cancelEditing}
              >
                Cancel
              </button>
            </div>
          </form>
        </section>
      )}
    </div>
  )
}
