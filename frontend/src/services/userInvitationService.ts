export type InvitationRole = 'INTERN' | 'SUPERVISOR' | 'HR';

export type InvitationStatus =
    | 'PENDING'
    | 'EXPIRED'
    | 'ACCEPTED'
    | 'REVOKED';

export interface CreateInvitationRequest {
    fullName: string;
    email: string;
    role: InvitationRole;
}

export interface AcceptInvitationRequest {
    token: string;
    password: string;
    confirmPassword: string;
}

export interface UserInvitationResponse {
    id: number;
    organisationId: number;
    invitedBy: number;
    fullName: string;
    email: string;
    role: InvitationRole;
    status: InvitationStatus;
    expiresAt: string;
    lastSentAt: string;
    acceptedAt: string | null;
    revokedAt: string | null;
    revokedBy: number | null;
    acceptedUserId: number | null;
    createdAt: string;
    updatedAt: string;
}

interface CsrfResponse {
    headerName: string;
    token: string;
}

interface MessageResponse {
    message: string;
}

async function getCsrfToken(): Promise<CsrfResponse> {
    const response = await fetch('/api/csrf', {
        method: 'GET',
        credentials: 'same-origin',
        cache: 'no-store',
    });

    if (!response.ok) {
        throw new Error(
            'Unable to initialise a secure connection. Please try again.'
        );
    }

    return response.json();
}

function getErrorMessage(status: number): string {
    switch (status) {
        case 400:
            return 'Invalid request or expired invitation. Please check your details.';
        case 401:
            return 'Your session has expired. Please sign in again.';
        case 403:
            return 'You do not have permission to perform this action.';
        case 404:
            return 'Invitation not found.';
        case 409:
            return 'An account or invitation already exists, or this action is no longer available.';
        case 429:
            return 'Please wait before trying again.';
        default:
            return 'Something went wrong. Please try again.';
    }
}

async function request<T>(
    url: string,
    method: 'GET' | 'POST' = 'GET',
    body?: unknown
): Promise<T> {
    const headers: Record<string, string> = {
        Accept: 'application/json',
    };

    if (method === 'POST') {
        const csrf = await getCsrfToken();

        headers[csrf.headerName] = csrf.token;
        headers['Content-Type'] = 'application/json';
    }

    const response = await fetch(url, {
        method,
        credentials: 'same-origin',
        cache: 'no-store',
        headers,
        body: body === undefined
            ? undefined
            : JSON.stringify(body),
    });

    if (!response.ok) {
        throw new Error(getErrorMessage(response.status));
    }

    return response.json() as Promise<T>;
}

export function createInvitation(
    data: CreateInvitationRequest
): Promise<UserInvitationResponse> {
    return request<UserInvitationResponse>(
        '/api/organisation/invitations',
        'POST',
        data
    );
}

export function getInvitations(): Promise<UserInvitationResponse[]> {
    return request<UserInvitationResponse[]>(
        '/api/organisation/invitations'
    );
}

export function getInvitation(
    invitationId: number
): Promise<UserInvitationResponse> {
    return request<UserInvitationResponse>(
        `/api/organisation/invitations/${invitationId}`
    );
}

export function resendInvitation(
    invitationId: number
): Promise<UserInvitationResponse> {
    return request<UserInvitationResponse>(
        `/api/organisation/invitations/${invitationId}/resend`,
        'POST'
    );
}

export function cancelInvitation(
    invitationId: number
): Promise<UserInvitationResponse> {
    return request<UserInvitationResponse>(
        `/api/organisation/invitations/${invitationId}/cancel`,
        'POST'
    );
}

export function acceptInvitation(
    data: AcceptInvitationRequest
): Promise<MessageResponse> {
    return request<MessageResponse>(
        '/api/invitations/accept',
        'POST',
        data
    );
}