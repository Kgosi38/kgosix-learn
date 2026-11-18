
import {
  useCallback,
  useEffect,
  useMemo,
  useRef,
  type KeyboardEvent,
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

type SelectOption<T extends string> = { value: T; label: string }

function ModernSelect<T extends string>({
  id, value, options, onChange, disabled = false,
}: {
  id: string
  value: T
  options: SelectOption<T>[]
  onChange: (value: T) => void
  disabled?: boolean
}) {
  const [open, setOpen] = useState(false)
  const rootRef = useRef<HTMLDivElement>(null)
  const triggerRef = useRef<HTMLButtonElement>(null)
  const optionRefs = useRef<Array<HTMLButtonElement | null>>([])
  const selectedIndex = Math.max(0, options.findIndex((option) => option.value === value))

  useEffect(() => {
    if (!open) return
    const closeOutside = (event: PointerEvent) => {
      if (!rootRef.current?.contains(event.target as Node)) setOpen(false)
    }
    document.addEventListener('pointerdown', closeOutside)
    return () => document.removeEventListener('pointerdown', closeOutside)
  }, [open])

  useEffect(() => {
    if (disabled) setOpen(false)
  }, [disabled])

  function selectOption(next: T) {
    onChange(next)
    setOpen(false)
    triggerRef.current?.focus()
  }

  function onTriggerKeyDown(event: KeyboardEvent<HTMLButtonElement>) {
    if (disabled) return
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault()
      if (!open) {
        setOpen(true)
        requestAnimationFrame(() => optionRefs.current[selectedIndex]?.focus())
      } else {
        const delta = event.key === 'ArrowDown' ? 1 : -1
        const next = (selectedIndex + delta + options.length) % options.length
        selectOption(options[next].value)
      }
    } else if (event.key === 'Escape') {
      setOpen(false)
    }
  }

  function onOptionKeyDown(event: KeyboardEvent<HTMLButtonElement>, index: number) {
    if (event.key === 'Escape' || event.key === 'Tab') {
      setOpen(false)
      if (event.key === 'Escape') {
        event.preventDefault()
        triggerRef.current?.focus()
      }
    } else if (event.key === 'ArrowDown' || event.key === 'ArrowUp' || event.key === 'Home' || event.key === 'End') {
      event.preventDefault()
      const next = event.key === 'Home' ? 0 : event.key === 'End' ? options.length - 1 :
        (index + (event.key === 'ArrowDown' ? 1 : -1) + options.length) % options.length
      optionRefs.current[next]?.focus()
    }
  }

  return (
    <div className="wt-select" ref={rootRef}>
      <button
        ref={triggerRef}
        id={id}
        type="button"
        className="wt-select-trigger"
        aria-haspopup="listbox"
        aria-expanded={open}
        aria-controls={`${id}-options`}
        disabled={disabled}
        onKeyDown={onTriggerKeyDown}
        onClick={() => {
          setOpen((current) => !current)
        }}
      >
        <span>{options[selectedIndex]?.label ?? 'Select an option'}</span>
        <svg className={open ? 'wt-chevron wt-chevron-open' : 'wt-chevron'} width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
          <path d="m6 9 6 6 6-6" />
        </svg>
      </button>
      {open && (
        <div id={`${id}-options`} className="wt-select-menu" role="listbox" aria-labelledby={id}>
          {options.map((option, index) => (
            <button
              key={option.value}
              ref={(node) => { optionRefs.current[index] = node }}
              type="button"
              role="option"
              aria-selected={option.value === value}
              className={option.value === value ? 'wt-select-option wt-selected' : 'wt-select-option'}
              onKeyDown={(event) => onOptionKeyDown(event, index)}
              onClick={() => selectOption(option.value)}
            >
              <span>{option.label}</span>
              {option.value === value && <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="m5 12 4 4L19 6" /></svg>}
            </button>
          ))}
        </div>
      )}
    </div>
  )
}

const styles = `
.wt-users { display: grid; gap: 24px; color: #172a23; }
.wt-users .admin-section { min-width: 0; }
.wt-users .admin-section-heading h2 { letter-spacing: -.035em; }
.wt-stat-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(155px, 1fr)); gap: 14px; margin-top: 22px; }
.wt-stat-card { display: flex; flex-direction: column; align-items: flex-start; justify-content: space-between; min-height: 122px; padding: 20px; border: 1px solid #e5ece8; border-radius: 15px; background: #fff; box-shadow: 0 2px 9px rgba(15,60,40,.025); gap: 18px; }
.wt-stat-label { display: block; font-size: 13px; line-height: 1.4; font-weight: 600; color: #64776e; }
.wt-stat-value { display: block; font-size: 30px; line-height: 1; font-weight: 750; letter-spacing: -.045em; color: #183e2e; font-variant-numeric: tabular-nums; }
.wt-users .form-group { min-width: 0; }
.wt-users .form-group > label { display: block; margin-bottom: 8px; font-size: 13px; font-weight: 650; color: #304b3d; }
.wt-users .form-group > input, .wt-users .password-wrapper input { box-sizing: border-box; width: 100%; min-height: 46px; padding: 11px 14px; border: 1px solid #dce6df; border-radius: 11px; background: #fff; color: #193a2a; font: inherit; transition: border-color .15s, box-shadow .15s; }
.wt-users .form-group > input:focus, .wt-users .password-wrapper input:focus { outline: none; border-color: #26845e; box-shadow: 0 0 0 3px rgba(38,132,94,.12); }
.wt-users .password-wrapper { position: relative; }
.wt-users .password-wrapper input { padding-right: 76px; }
.wt-users .password-toggle { position: absolute; right: 8px; top: 50%; transform: translateY(-50%); border: 0; background: transparent; color: #176347; font-size: 12px; font-weight: 700; cursor: pointer; padding: 8px; }
.wt-select { position: relative; width: 100%; }
.wt-select-trigger { box-sizing: border-box; width: 100%; min-height: 46px; display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 11px 14px; border: 1px solid #dce6df; border-radius: 11px; background: #fff; color: #193a2a; font: inherit; font-size: 14px; font-weight: 500; text-align: left; cursor: pointer; transition: border-color .15s, box-shadow .15s; }
.wt-select-trigger:hover:not(:disabled) { border-color: #8bbba3; }
.wt-select-trigger:focus-visible, .wt-select-trigger[aria-expanded=true] { outline: none; border-color: #26845e; box-shadow: 0 0 0 3px rgba(38,132,94,.12); }
.wt-select-trigger:disabled { opacity: .55; cursor: not-allowed; }
.wt-chevron { flex: 0 0 auto; color: #60786c; transition: transform .15s; }
.wt-chevron-open { transform: rotate(180deg); }
.wt-select-menu { position: absolute; z-index: 60; top: calc(100% + 6px); left: 0; right: 0; max-height: 250px; overflow-y: auto; padding: 6px; border: 1px solid #e0e9e3; border-radius: 12px; background: #fff; box-shadow: 0 12px 32px rgba(22,54,39,.14); }
.wt-select-option { display: flex; width: 100%; align-items: center; justify-content: space-between; gap: 8px; padding: 11px 12px; border: 0; border-radius: 8px; background: transparent; color: #274535; font: inherit; font-size: 14px; text-align: left; cursor: pointer; }
.wt-select-option:hover, .wt-select-option:focus-visible { outline: none; background: #f0f7f2; }
.wt-select-option.wt-selected { background: #e9f4ec; color: #176443; font-weight: 650; }
.wt-user-toolbar { display: flex; flex-wrap: wrap; align-items: flex-end; gap: 12px; margin: 20px 0; }
.wt-user-toolbar .form-group { flex: 1 1 170px; }
.wt-user-toolbar .wt-search { flex: 2 1 230px; }
.wt-table-wrap { width: 100%; overflow-x: auto; border: 1px solid #e6eee8; border-radius: 13px; }
.wt-users table { width: 100%; border-collapse: collapse; text-align: left; }
.wt-users th { background: #f8fbf9; color: #65766d; font-size: 12px; font-weight: 700; white-space: nowrap; }
.wt-users tbody tr:hover { background: #fbfdfb; }
.wt-users td { font-size: 13px; }
.wt-action { border: 1px solid #dce8df; background: white; color: #245d43; border-radius: 8px; padding: 8px 12px; font: inherit; font-size: 12px; font-weight: 650; cursor: pointer; }
.wt-action:hover:not(:disabled) { background: #f1f8f3; }
.wt-action:disabled { opacity: .55; cursor: not-allowed; }
.wt-error { padding: 14px 16px; border-radius: 11px; background: #fff5f4; border: 1px solid #f4d4d0; color: #ad332d; font-size: 13px; line-height: 1.5; }
.wt-success { padding: 12px 15px; border-radius: 10px; background: #eff8f1; color: #176343; font-size: 13px; }
.wt-empty { padding: 24px; text-align: center; color: #65776c; border: 1px dashed #dce8df; border-radius: 12px; background: #fcfdfc; }
@media (max-width: 620px) { .wt-stat-grid { grid-template-columns: repeat(2,minmax(0,1fr)); } .wt-stat-card { min-height: 105px; padding: 16px; } .wt-stat-value { font-size: 26px; } }
`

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
  const [usersLoaded, setUsersLoaded] = useState(false)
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
      void loadUsers()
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
    <div className="wt-users">
      <style>{styles}</style>
      {/* Overview */}
      <section className="admin-section">
        <div className="admin-section-heading">
          <h2>Manage organisation users</h2>
          <p>
            Register, view and manage interns and supervisors
            within your organisation.
          </p>
        </div>

        <div className="wt-stat-grid">
          {([
            ['Total users', users.length],
            ['Interns', internCount],
            ['Supervisors', supervisorCount],
            ['Active', activeCount],
            ['Inactive', inactiveCount],
          ] as const).map(([label, count]) => (
            <div className="wt-stat-card" key={label}>
              <span className="wt-stat-label">{label}</span>
              <strong className="wt-stat-value">
                {loadingUsers ? '…' : usersLoaded ? count : '—'}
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
            <ModernSelect
              id="organisation-user-role"
              value={role}
              disabled={submitting}
              onChange={setRole}
              options={[
                { value: 'INTERN', label: 'Intern' },
                { value: 'SUPERVISOR', label: 'Supervisor' },
              ]}
            />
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

        <div className="wt-user-toolbar">
          <div
            className="form-group"
            style={{ flex: '2 1 230px' }}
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
            <ModernSelect<RoleFilter>
              id="organisation-role-filter"
              value={roleFilter}
              onChange={setRoleFilter}
              options={[
                { value: 'ALL', label: 'All roles' },
                { value: 'INTERN', label: 'Interns' },
                { value: 'SUPERVISOR', label: 'Supervisors' },
              ]}
            />
          </div>

          <div
            className="form-group"
            style={{ flex: '1 1 150px' }}
          >
            <label htmlFor="organisation-status-filter">
              Status
            </label>
            <ModernSelect<StatusFilter>
              id="organisation-status-filter"
              value={statusFilter}
              onChange={setStatusFilter}
              options={[
                { value: 'ALL', label: 'All statuses' },
                { value: 'ACTIVE', label: 'Active' },
                { value: 'INACTIVE', label: 'Inactive' },
              ]}
            />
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
          <p role="alert" className="wt-error">
            {usersError}
          </p>
        )}

        {directoryMessage && (
          <p role="status" className="wt-success">
            {directoryMessage}
          </p>
        )}

        {loadingUsers ? (
          <p role="status">Loading organisation users...</p>
        ) : !usersLoaded ? (
          <div className="wt-empty" role="status">Unable to load the directory. Check the error above and try Refresh.</div>
        ) : filteredUsers.length === 0 ? (
          <p className="wt-empty">
            {users.length === 0
              ? 'No organisation users found.'
              : 'No users match your search or filters.'}
          </p>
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
                          className="wt-action"
                          disabled={changingStatusId !== null}
                          onClick={() => startEditing(user)}
                        >
                          Edit
                        </button>

                        <button
                          type="button"
                          className="wt-action"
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
          {usersLoaded
            ? `Showing ${filteredUsers.length} of ${users.length} organisation users.`
            : 'Directory data unavailable.'}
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
