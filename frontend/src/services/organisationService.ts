
import type { Organisation } from '../types/organisation'

const API_URL = '/api/organisations'

export type CreateOrganisationRequest = {
  name: string
  contactEmail: string
}

export type UpdateOrganisationRequest = {
  name: string
  contactEmail: string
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

export async function getOrganisations(): Promise<Organisation[]> {
  const response = await fetch(API_URL, {
    method: 'GET',
    credentials: 'include',
    headers: {
      Accept: 'application/json',
    },
    cache: 'no-store',
  })

  if (response.status === 401) {
    throw new Error(
      'Your session has expired. Please sign in again.'
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to view organisations.'
    )
  }

  if (!response.ok) {
    throw new Error(
      'Unable to load organisations. Please try again.'
    )
  }

  const data: unknown = await response.json()

  if (!Array.isArray(data)) {
    throw new Error(
      'The server returned an unexpected organisations response.'
    )
  }

  return data as Organisation[]
}

export async function createOrganisation(
  organisation: CreateOrganisationRequest
): Promise<Organisation> {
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
      name: organisation.name.trim(),
      contactEmail: organisation.contactEmail.trim(),
    }),
  })

  if (response.status === 401) {
    throw new Error(
      'Your session has expired. Please sign in again.'
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to register organisations, or your security token has expired.'
    )
  }

  if (response.status === 400) {
    throw new Error(
      'Invalid organisation details. Check the name and email address.'
    )
  }

  if (response.status === 409) {
    throw new Error(
      'An organisation with these details may already exist.'
    )
  }

  if (!response.ok) {
    throw new Error(
      'Unable to register organisation. Please try again.'
    )
  }

  return (await response.json()) as Organisation
}

export async function updateOrganisation(
  organisationId: number,
  organisation: UpdateOrganisationRequest
): Promise<Organisation> {
  const csrf = await getCsrfToken()

  const response = await fetch(`${API_URL}/${organisationId}`, {
    method: 'PUT',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify({
      name: organisation.name.trim(),
      contactEmail: organisation.contactEmail.trim(),
    }),
  })

  if (response.status === 401) {
    throw new Error(
      'Your session has expired. Please sign in again.'
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to edit organisations, or your security token has expired.'
    )
  }

  if (response.status === 400) {
    throw new Error(
      'Invalid organisation details. Check the name and email address.'
    )
  }

  if (response.status === 404) {
    throw new Error(
      'This organisation no longer exists. Refresh the list and try again.'
    )
  }

  if (response.status === 409) {
    throw new Error(
      'An organisation with these details may already exist.'
    )
  }

  if (!response.ok) {
    throw new Error(
      'Unable to update organisation. Please try again.'
    )
  }

  return (await response.json()) as Organisation
}

