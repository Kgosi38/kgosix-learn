
const API_URL = '/api/internships'

export type InternshipStatus =
  | 'ACTIVE'
  | 'COMPLETED'
  | 'CANCELLED'

export type Internship = {
  id: number
  organisationId: number
  internId: number
  supervisorId: number
  title: string
  startDate: string
  endDate: string | null
  requiredHours: number | null
  status: InternshipStatus
  createdAt: string | null
}

export type InternshipHoursSummary = {
  internshipId: number
  requiredHours: number
  approvedHours: number
  pendingHours: number
  draftHours: number
  rejectedHours: number
  remainingHours: number
  completionPercentage: number
  progressStatus: string
}

type CsrfToken = {
  headerName: string
  parameterName: string
  token: string
}

// =========================================================
// CSRF PROTECTION
// =========================================================

async function getCsrfToken(): Promise<CsrfToken> {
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
      'Unable to establish a secure connection. Please try again.',
    )
  }

  const csrf = (await response.json()) as CsrfToken

  if (
    !csrf ||
    typeof csrf.headerName !== 'string' ||
    !csrf.headerName ||
    typeof csrf.token !== 'string' ||
    !csrf.token
  ) {
    throw new Error(
      'Invalid security token received. Please refresh the page.',
    )
  }

  return csrf
}

// =========================================================
// GET MY INTERNSHIPS
// =========================================================

export async function getMyInternships(): Promise<Internship[]> {
  const response = await fetch(`${API_URL}/mine`, {
    method: 'GET',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      Accept: 'application/json',
    },
  })

  if (response.status === 401) {
    throw new Error(
      'Your session has expired. Please sign in again.',
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to view these internships.',
    )
  }

  if (!response.ok) {
    throw new Error(
      'Unable to load your internships. Please try again.',
    )
  }

  return (await response.json()) as Internship[]
}

// =========================================================
// GET INTERNSHIP HOURS SUMMARY
// =========================================================

export async function getInternshipHoursSummary(
  internshipId: number,
): Promise<InternshipHoursSummary> {
  if (
    !Number.isSafeInteger(internshipId) ||
    internshipId <= 0
  ) {
    throw new Error('Invalid internship ID.')
  }

  const response = await fetch(
    `${API_URL}/${internshipId}/hours-summary`,
    {
      method: 'GET',
      credentials: 'include',
      cache: 'no-store',
      headers: {
        Accept: 'application/json',
      },
    },
  )

  if (response.status === 401) {
    throw new Error(
      'Your session has expired. Please sign in again.',
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to view this internship summary.',
    )
  }

  if (response.status === 404) {
    throw new Error('Internship summary not found.')
  }

  if (!response.ok) {
    throw new Error(
      `Unable to load internship hours (HTTP ${response.status}).`,
    )
  }

  return (await response.json()) as InternshipHoursSummary
}

// =========================================================
// CHANGE INTERNSHIP STATUS
// =========================================================

export async function changeInternshipStatus(
  internshipId: number,
  newStatus: 'COMPLETED' | 'CANCELLED',
): Promise<Internship> {
  if (
    !Number.isSafeInteger(internshipId) ||
    internshipId <= 0
  ) {
    throw new Error('Invalid internship ID.')
  }

  if (
    newStatus !== 'COMPLETED' &&
    newStatus !== 'CANCELLED'
  ) {
    throw new Error('Invalid internship status.')
  }

  const csrf = await getCsrfToken()

  const response = await fetch(
    `${API_URL}/${internshipId}/status`,
    {
      method: 'PATCH',
      credentials: 'include',
      cache: 'no-store',
      headers: {
        Accept: 'application/json',
        'Content-Type': 'application/json',
        [csrf.headerName]: csrf.token,
      },
      body: JSON.stringify({
        status: newStatus,
      }),
    },
  )

  if (response.status === 401) {
    throw new Error(
      'Your session has expired. Please sign in again.',
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to change this internship. ' +
        'Please check your account permissions.',
    )
  }

  if (response.status === 404) {
    throw new Error('Internship not found.')
  }

  if (response.status === 409) {
    if (newStatus === 'COMPLETED') {
      throw new Error(
        'Unable to complete this internship. ' +
          'It may have pending supervisor approvals ' +
          'or its status may have already changed. ' +
          'Refresh the internship list and try again.',
      )
    }

    throw new Error(
      'This internship can no longer be cancelled. ' +
        'Refresh the internship list.',
    )
  }

  if (!response.ok) {
    throw new Error(
      `Unable to update internship status (HTTP ${response.status}).`,
    )
  }

  return (await response.json()) as Internship
}
