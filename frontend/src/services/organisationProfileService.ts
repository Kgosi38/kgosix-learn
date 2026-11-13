
export type OrganisationProfile = {
  id: number
  name: string
  contactEmail: string
}

const API_URL = '/api/organisation/me'

export async function getMyOrganisation(
  signal?: AbortSignal
): Promise<OrganisationProfile> {
  const response = await fetch(API_URL, {
    method: 'GET',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      Accept: 'application/json',
    },
    signal,
  })

  if (response.status === 401) {
    throw new Error(
      'Your session has expired. Please sign in again.'
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to view this organisation.'
    )
  }

  if (response.status === 404) {
    throw new Error(
      'Your organisation could not be found. Contact your platform administrator.'
    )
  }

  if (!response.ok) {
    throw new Error(
      'Unable to load your organisation. Please try again.'
    )
  }

  const organisation =
    (await response.json()) as OrganisationProfile

  if (
    typeof organisation.id !== 'number' ||
    typeof organisation.name !== 'string' ||
    typeof organisation.contactEmail !== 'string'
  ) {
    throw new Error(
      'The organisation profile response is invalid.'
    )
  }

  return organisation
}
