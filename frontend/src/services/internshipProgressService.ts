
const API_URL = '/api/internships/progress-dashboard'

export type InternshipProgressStatus =
  | 'NOT_CONFIGURED'
  | 'NOT_STARTED'
  | 'IN_PROGRESS'
  | 'COMPLETED'

export type InternshipProgress = {
  internshipId: number
  organisationId: number
  internId: number
  internName: string
  supervisorId: number
  supervisorName: string
  internshipTitle: string
  startDate: string
  endDate: string | null
  requiredHours: number | null
  approvedHours: number
  pendingHours: number
  remainingHours: number | null
  completionPercentage: number | null
  progressStatus: InternshipProgressStatus
}

export async function getInternshipProgressDashboard(
  signal?: AbortSignal
): Promise<InternshipProgress[]> {
  let response: Response

  try {
    response = await fetch(API_URL, {
      method: 'GET',
      credentials: 'include',
      cache: 'no-store',
      headers: {
        Accept: 'application/json',
      },
      signal,
    })
  } catch (error) {
    if (signal?.aborted) {
      throw error
    }

    throw new Error(
      'Unable to connect to the server. Please check your connection.'
    )
  }

  if (response.status === 401) {
    throw new Error(
      'Your session has expired. Please sign in again.'
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to view the internship progress dashboard.'
    )
  }

  if (!response.ok) {
    throw new Error(
      'Unable to load internship progress. Please try again.'
    )
  }

  const data: unknown = await response.json()

  if (!Array.isArray(data)) {
    throw new Error(
      'The server returned an unexpected dashboard response.'
    )
  }

  return data as InternshipProgress[]
}
