
const API_URL = '/api/notifications'

export type WorkTrailNotification = {
  id: number
  userId: number
  notificationType: string
  title: string
  message: string
  relatedLogbookEntryId: number | null
  read: boolean
  createdAt: string | null
  readAt: string | null
}

export type NotificationPage = {
  content: WorkTrailNotification[]
  totalElements: number
  totalPages: number
  number: number
  size: number
  first: boolean
  last: boolean
  empty: boolean
}

export type UnreadNotificationCount = {
  unreadCount: number
}

type CsrfResponse = {
  headerName: string
  parameterName: string
  token: string
}

// =========================================================
// GET CSRF TOKEN
// =========================================================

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

// =========================================================
// HANDLE API RESPONSES
// =========================================================

async function handleResponse<T>(
  response: Response,
): Promise<T> {
  if (response.status === 401) {
    throw new Error(
      'Your session has expired. Please sign in again.',
    )
  }

  if (response.status === 403) {
    throw new Error(
      'You do not have permission to access notifications.',
    )
  }

  if (response.status === 404) {
    throw new Error('Notification not found.')
  }

  if (response.status === 400) {
    throw new Error('Invalid notification request.')
  }

  if (!response.ok) {
    throw new Error(
      'Unable to process the notification request. Please try again.',
    )
  }

  return (await response.json()) as T
}

// =========================================================
// GET ALL NOTIFICATIONS
// =========================================================

export async function getNotifications(
  page = 0,
  size = 20,
): Promise<NotificationPage> {
  const response = await fetch(
    `${API_URL}?page=${page}&size=${size}`,
    {
      method: 'GET',
      credentials: 'include',
      cache: 'no-store',
      headers: {
        Accept: 'application/json',
      },
    },
  )

  return handleResponse<NotificationPage>(response)
}

// =========================================================
// GET UNREAD NOTIFICATIONS
// =========================================================

export async function getUnreadNotifications(
  page = 0,
  size = 20,
): Promise<NotificationPage> {
  const response = await fetch(
    `${API_URL}/unread?page=${page}&size=${size}`,
    {
      method: 'GET',
      credentials: 'include',
      cache: 'no-store',
      headers: {
        Accept: 'application/json',
      },
    },
  )

  return handleResponse<NotificationPage>(response)
}

// =========================================================
// GET UNREAD COUNT
// =========================================================

export async function getUnreadNotificationCount(): Promise<number> {
  const response = await fetch(`${API_URL}/unread-count`, {
    method: 'GET',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      Accept: 'application/json',
    },
  })

  const result =
    await handleResponse<UnreadNotificationCount>(response)

  return result.unreadCount
}

// =========================================================
// MARK ONE NOTIFICATION AS READ
// =========================================================

export async function markNotificationAsRead(
  notificationId: number,
): Promise<WorkTrailNotification> {
  const csrf = await getCsrfToken()

  const response = await fetch(
    `${API_URL}/${notificationId}/read`,
    {
      method: 'PATCH',
      credentials: 'include',
      cache: 'no-store',
      headers: {
        Accept: 'application/json',
        [csrf.headerName]: csrf.token,
      },
    },
  )

  return handleResponse<WorkTrailNotification>(response)
}

// =========================================================
// MARK ALL NOTIFICATIONS AS READ
// =========================================================

export async function markAllNotificationsAsRead(): Promise<number> {
  const csrf = await getCsrfToken()

  const response = await fetch(`${API_URL}/read-all`, {
    method: 'PATCH',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      Accept: 'application/json',
      [csrf.headerName]: csrf.token,
    },
  })

  return handleResponse<number>(response)
}
