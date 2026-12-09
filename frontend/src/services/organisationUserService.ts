
const API_URL = '/api/organisation/users'

export type OrganisationUserRole = 'INTERN' | 'SUPERVISOR' | 'HR'

export type CreateOrganisationUserRequest = {
  fullName: string
  email: string
  password: string
  role: OrganisationUserRole
}

// Used by internship assignment dropdowns.
export type OrganisationUser = {
  id: number
  fullName: string
  role: OrganisationUserRole
}

// Used by the complete organisation user directory.
export type OrganisationUserDetails = {
  id: number
  fullName: string
  email: string
  role: OrganisationUserRole
  enabled: boolean
  createdAt: string | null
}

export type UpdateOrganisationUserRequest = {
  fullName: string
  email: string
}

export type UpdateUserStatusRequest = {
  enabled: boolean
}

type CsrfResponse = {
  headerName: string
  parameterName: string
  token: string
}

// ======================================================
// SECURITY HELPERS
// ======================================================

async function getCsrfToken(): Promise<CsrfResponse> {
  const response = await fetch('/api/csrf', {
    method: 'GET',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      Accept: 'application/json',
    },
  })

  if (!response.ok) {
    throw new Error(
      'Unable to prepare a secure request. Please try again.',
    )
  }

  const data = (await response.json()) as CsrfResponse

  if (!data.headerName || !data.token) {
    throw new Error('Invalid CSRF token response.')
  }

  return data
}

function handleApiError(
  response: Response,
  fallbackMessage: string,
): void {
  if (response.status === 401) {
    throw new Error(
      'Your session has expired. Please sign in again.',
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to perform this action, or your security token has expired.',
    )
  }

  if (response.status === 404) {
    throw new Error(
      'The selected user could not be found.',
    )
  }

  if (response.status === 409) {
    throw new Error(
      'An account with this email address already exists.',
    )
  }

  if (response.status === 400) {
    throw new Error(
      'Invalid request details. Please check your information.',
    )
  }

  if (!response.ok) {
    throw new Error(fallbackMessage)
  }
}

function validateUserDetails(
  fullName: string,
  email: string,
): {
  fullName: string
  email: string
} {
  const cleanedName = fullName.trim()
  const cleanedEmail = email.trim().toLowerCase()

  if (!cleanedName || !cleanedEmail) {
    throw new Error(
      'Full name and email address are required.',
    )
  }

  if (
    cleanedName.length > 150 ||
    cleanedEmail.length > 255
  ) {
    throw new Error(
      'Name or email address is too long.',
    )
  }

  return {
    fullName: cleanedName,
    email: cleanedEmail,
  }
}

function validateUserId(userId: number): void {
  if (!Number.isSafeInteger(userId) || userId <= 0) {
    throw new Error('Invalid user ID.')
  }
}

// ======================================================
// CREATE ORGANISATION USER
// ======================================================

export async function createOrganisationUser(
  user: CreateOrganisationUserRequest,
): Promise<OrganisationUser> {
  const { fullName, email } = validateUserDetails(
    user.fullName,
    user.email,
  )

  if (
    user.password.length < 12 ||
    user.password.length > 72
  ) {
    throw new Error(
      'Password must contain between 12 and 72 characters.',
    )
  }

  if (
    user.role !== 'INTERN' &&
    user.role !== 'SUPERVISOR' &&
    user.role !== 'HR'
  ) {
    throw new Error('Select a valid account role.')
  }

  const csrf = await getCsrfToken()

  const response = await fetch(API_URL, {
    method: 'POST',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify({
      fullName,
      email,
      password: user.password,
      role: user.role,
    }),
  })

  handleApiError(
    response,
    'Unable to register the user. Please try again.',
  )

  return (await response.json()) as OrganisationUser
}

// ======================================================
// GET ACTIVE ASSIGNABLE USERS
// ======================================================

export async function getAssignableOrganisationUsers(): Promise<
  OrganisationUser[]
> {
  const response = await fetch(`${API_URL}/assignable`, {
    method: 'GET',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      Accept: 'application/json',
    },
  })

  handleApiError(
    response,
    'Unable to load assignable users. Please try again.',
  )

  return (await response.json()) as OrganisationUser[]
}

// ======================================================
// GET ALL ORGANISATION USERS
// ======================================================

export async function getOrganisationUsers(): Promise<
  OrganisationUserDetails[]
> {
  const response = await fetch(API_URL, {
    method: 'GET',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      Accept: 'application/json',
    },
  })

  handleApiError(
    response,
    'Unable to load organisation users. Please try again.',
  )

  return (await response.json()) as OrganisationUserDetails[]
}

// ======================================================
// GET ONE ORGANISATION USER
// ======================================================

export async function getOrganisationUser(
  userId: number,
): Promise<OrganisationUserDetails> {
  validateUserId(userId)

  const response = await fetch(`${API_URL}/${userId}`, {
    method: 'GET',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      Accept: 'application/json',
    },
  })

  handleApiError(
    response,
    'Unable to load user details. Please try again.',
  )

  return (await response.json()) as OrganisationUserDetails
}

// ======================================================
// UPDATE USER NAME AND EMAIL
// ======================================================

export async function updateOrganisationUser(
  userId: number,
  request: UpdateOrganisationUserRequest,
): Promise<OrganisationUserDetails> {
  validateUserId(userId)

  const { fullName, email } = validateUserDetails(
    request.fullName,
    request.email,
  )

  const csrf = await getCsrfToken()

  const response = await fetch(`${API_URL}/${userId}`, {
    method: 'PUT',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify({
      fullName,
      email,
    }),
  })

  handleApiError(
    response,
    'Unable to update the user. Please try again.',
  )

  return (await response.json()) as OrganisationUserDetails
}

// ======================================================
// ACTIVATE OR DEACTIVATE USER
// ======================================================

export async function updateOrganisationUserStatus(
  userId: number,
  request: UpdateUserStatusRequest,
): Promise<OrganisationUserDetails> {
  validateUserId(userId)

  const csrf = await getCsrfToken()

  const response = await fetch(
    `${API_URL}/${userId}/status`,
    {
      method: 'PATCH',
      credentials: 'include',
      cache: 'no-store',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
        [csrf.headerName]: csrf.token,
      },
      body: JSON.stringify({
        enabled: request.enabled,
      }),
    },
  )

  handleApiError(
    response,
    'Unable to change account status. Please try again.',
  )

  return (await response.json()) as OrganisationUserDetails
}
