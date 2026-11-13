
const API_URL = '/api/organisation-admins'

export type CreateOrganisationAdminRequest = {
  organisationId: number
  fullName: string
  email: string
  password: string
}

export type OrganisationAdmin = {
  id: number
  organisationId: number
  fullName: string
  email: string
  role: 'ADMIN'
  enabled: boolean
}

type CsrfResponse = {
  headerName: string
  parameterName: string
  token: string
}

async function getCsrfToken(): Promise<CsrfResponse> {
  const response = await fetch('/api/csrf', {
    method: 'GET',
    credentials: 'include',
    cache: 'no-store',
  })

  if (!response.ok) {
    throw new Error(
      'Unable to prepare a secure request. Please try again.'
    )
  }

  const data: CsrfResponse = await response.json()

  if (!data.headerName || !data.token) {
    throw new Error('Invalid CSRF token response.')
  }

  return data
}

export async function createOrganisationAdmin(
  admin: CreateOrganisationAdminRequest
): Promise<OrganisationAdmin> {
  const csrf = await getCsrfToken()

  const response = await fetch(API_URL, {
    method: 'POST',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify({
      organisationId: admin.organisationId,
      fullName: admin.fullName.trim(),
      email: admin.email.trim().toLowerCase(),
      password: admin.password,
    }),
  })

  if (response.status === 401) {
    throw new Error(
      'Your session has expired. Please sign in again.'
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to create organisation administrators, or your security token has expired.'
    )
  }

  if (response.status === 400) {
    throw new Error(
      'Invalid administrator details. Check the name, email and password. Passwords must contain at least 12 characters.'
    )
  }

  if (response.status === 404) {
    throw new Error(
      'The selected organisation no longer exists. Refresh the organisation list and try again.'
    )
  }

  if (response.status === 409) {
    throw new Error(
      'An account with this email address already exists.'
    )
  }

  if (!response.ok) {
    throw new Error(
      'Unable to create organisation administrator. Please try again.'
    )
  }

  const data: OrganisationAdmin = await response.json()

  return data
}
