export type BusinessRegistrationStatus =
  | 'PENDING_VERIFICATION'
  | 'PENDING_APPROVAL'
  | 'APPROVED'
  | 'REJECTED'
  | 'ACTIVATED'

export type LegalVersions = {
  termsVersion: string
  privacyPolicyVersion: string
}

export type BusinessRegistrationRequest = {
  organisationName: string
  registrationNumber: string
  industry: string
  contactNumber: string
  estimatedInterns: number
  representativeName: string
  email: string
  termsAccepted: boolean
  privacyAcknowledged: boolean
  representativeAuthorised: boolean
  termsVersion: string
  privacyPolicyVersion: string
}

export type BusinessRegistrationResponse = {
  id: number
  organisationName: string
  registrationNumber: string
  industry: string
  contactNumber: string
  estimatedInterns: number
  representativeName: string
  email: string
  status: BusinessRegistrationStatus
  emailVerifiedAt: string | null
  organisationId: number | null
  reviewedBy: number | null
  reviewedAt: string | null
  rejectionReason: string | null
  termsVersion: string
  termsAcceptedAt: string
  privacyPolicyVersion: string
  privacyAcknowledgedAt: string
  representativeAuthorised: boolean
  activatedAt: string | null
  createdAt: string
  updatedAt: string
}

export type MessageResponse = {
  message: string
}

type CsrfToken = {
  headerName: string
  parameterName: string
  token: string
}

const PUBLIC_API = '/api/business-registrations'

const ADMIN_API = '/api/platform/business-registrations'

async function getCsrfToken(): Promise<CsrfToken> {
  const response = await fetch('/api/csrf', {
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

  return (await response.json()) as CsrfToken
}

async function handleResponse<T>(
  response: Response,
): Promise<T> {
  if (!response.ok) {
    switch (response.status) {
      case 400:
        throw new Error(
          'Invalid request. Check your details or request a new link.',
        )

      case 401:
        throw new Error(
          'Please sign in to continue.',
        )

      case 403:
        throw new Error(
          'This request was blocked or you do not have permission.',
        )

      case 404:
        throw new Error(
          'The requested application could not be found.',
        )

      case 409:
        throw new Error(
          'This action conflicts with the current application status.',
        )

      case 429:
        throw new Error(
          'Too many requests. Please wait and try again.',
        )

      default:
        throw new Error(
          'WorkTrail is temporarily unable to process your request.',
        )
    }
  }

  return (await response.json()) as T
}

async function getRequest<T>(
  url: string,
): Promise<T> {
  const response = await fetch(url, {
    method: 'GET',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      Accept: 'application/json',
    },
  })

  return handleResponse<T>(response)
}

async function postRequest<T>(
  url: string,
  body?: unknown,
): Promise<T> {
  const csrf = await getCsrfToken()

  const response = await fetch(url, {
    method: 'POST',
    credentials: 'include',
    cache: 'no-store',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      [csrf.headerName]: csrf.token,
    },
    body:
      body === undefined
        ? undefined
        : JSON.stringify(body),
  })

  return handleResponse<T>(response)
}

export function getLegalVersions():
  Promise<LegalVersions> {
  return getRequest<LegalVersions>(
    `${PUBLIC_API}/legal-versions`,
  )
}

export function registerBusiness(
  request: BusinessRegistrationRequest,
): Promise<MessageResponse> {
  return postRequest<MessageResponse>(
    PUBLIC_API,
    request,
  )
}

export function verifyBusinessEmail(
  token: string,
): Promise<MessageResponse> {
  return postRequest<MessageResponse>(
    `${PUBLIC_API}/verify-email`,
    { token },
  )
}

export function activateBusinessAccount(
  token: string,
  password: string,
  confirmPassword: string,
): Promise<MessageResponse> {
  return postRequest<MessageResponse>(
    `${PUBLIC_API}/activate`,
    {
      token,
      password,
      confirmPassword,
    },
  )
}

export function resendBusinessEmail(
  email: string,
): Promise<MessageResponse> {
  return postRequest<MessageResponse>(
    `${PUBLIC_API}/resend-email`,
    { email: email.trim() },
  )
}

export function getBusinessRegistrations(
  status?: BusinessRegistrationStatus,
): Promise<BusinessRegistrationResponse[]> {
  const url = status
    ? `${ADMIN_API}?status=${encodeURIComponent(status)}`
    : ADMIN_API

  return getRequest<BusinessRegistrationResponse[]>(
    url,
  )
}

export function getBusinessRegistration(
  id: number,
): Promise<BusinessRegistrationResponse> {
  return getRequest<BusinessRegistrationResponse>(
    `${ADMIN_API}/${id}`,
  )
}

export function approveBusinessRegistration(
  id: number,
): Promise<BusinessRegistrationResponse> {
  return postRequest<BusinessRegistrationResponse>(
    `${ADMIN_API}/${id}/approve`,
  )
}

export function rejectBusinessRegistration(
  id: number,
  reason: string,
): Promise<BusinessRegistrationResponse> {
  return postRequest<BusinessRegistrationResponse>(
    `${ADMIN_API}/${id}/reject`,
    { reason: reason.trim() },
  )
}