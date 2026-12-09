
const API_URL = '/api/logbook-entries'

export type LogbookStatus =
  | 'DRAFT'
  | 'SUBMITTED'
  | 'APPROVED'
  | 'REJECTED'
  | 'HR_REJECTED'

export type LogbookEntry = {
  id: number
  internshipId: number
  entryDate: string
  activities: string
  hoursWorked: number
  status: LogbookStatus
  supervisorFeedback: string | null
  reviewedAt: string | null
  createdAt: string | null
  updatedAt: string
  version: number
}

export type CreateLogbookEntryRequest = {
  internshipId: number
  entryDate: string
  activities: string
  hoursWorked: number
}

export type UpdateLogbookEntryRequest = {
  activities: string
  hoursWorked: number
  version: number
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
    headers: {
      Accept: 'application/json',
    },
  })

  if (!response.ok) {
    throw new Error(
      'Unable to prepare a secure request. Please sign in again.',
    )
  }

  const csrf = (await response.json()) as CsrfResponse

  if (!csrf.headerName || !csrf.token) {
    throw new Error('Invalid CSRF token response.')
  }

  return csrf
}

async function handleResponse(
  response: Response,
): Promise<LogbookEntry> {
  if (response.status === 401) {
    throw new Error(
      'Your session has expired. Please sign in again.',
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to perform this action.',
    )
  }

  if (response.status === 404) {
    throw new Error('Logbook entry or internship not found.')
  }

  if (response.status === 409) {
    throw new Error(
      'This entry already exists or its status has changed. Refresh and try again.',
    )
  }

  if (response.status === 400) {
    throw new Error(
      'Invalid logbook details. Check the date, activities and hours.',
    )
  }

  if (!response.ok) {
    throw new Error(
      'Unable to process the logbook request. Please try again.',
    )
  }

  return (await response.json()) as LogbookEntry
}

async function postAction(
  entryId: number,
  action: 'submit' | 'approve',
): Promise<LogbookEntry> {
  const csrf = await getCsrfToken()

  const response = await fetch(
    `${API_URL}/${entryId}/${action}`,
    {
      method: 'POST',
      credentials: 'include',
      cache: 'no-store',
      headers: {
        Accept: 'application/json',
        [csrf.headerName]: csrf.token,
      },
    },
  )

  return handleResponse(response)
}

export async function createLogbookEntry(
  request: CreateLogbookEntryRequest,
): Promise<LogbookEntry> {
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
    body: JSON.stringify(request),
  })

  return handleResponse(response)
}

export async function getLogbookEntries(
  internshipId: number,
): Promise<LogbookEntry[]> {
  const response = await fetch(
    `${API_URL}/internship/${internshipId}`,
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
    throw new Error('Please sign in again.')
  }

  if (response.status === 403) {
    throw new Error(
      'You cannot view entries for this internship.',
    )
  }

  if (!response.ok) {
    throw new Error('Unable to load logbook entries.')
  }

  return (await response.json()) as LogbookEntry[]
}

export async function updateLogbookEntry(
  entryId: number,
  request: UpdateLogbookEntryRequest,
): Promise<LogbookEntry> {
  const csrf = await getCsrfToken()

  const response = await fetch(`${API_URL}/${entryId}`, {
    method: 'PUT',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify(request),
  })

  return handleResponse(response)
}

export async function submitLogbookEntry(
  entryId: number,
): Promise<LogbookEntry> {
  return postAction(entryId, 'submit')
}

export async function approveLogbookEntry(
  entryId: number,
): Promise<LogbookEntry> {
  return postAction(entryId, 'approve')
}

export async function rejectLogbookEntry(
  entryId: number,
  feedback: string,
): Promise<LogbookEntry> {
  const csrf = await getCsrfToken()

  const response = await fetch(
    `${API_URL}/${entryId}/reject`,
    {
      method: 'POST',
      credentials: 'include',
      cache: 'no-store',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
        [csrf.headerName]: csrf.token,
      },
      body: JSON.stringify({ feedback }),
    },
  )

  return handleResponse(response)
}
