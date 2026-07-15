import type {
  ApiEnvelope,
  ApiErrorEnvelope,
  AuthErrorCode,
  CaptchaChallenge,
  LoginRequest,
  LoginResult,
} from './auth.types';

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/$/, '');
const REQUEST_TIMEOUT_MS = 8_000;

export class AuthApiError extends Error {
  readonly code: AuthErrorCode | 'NETWORK_ERROR' | 'TIMEOUT' | 'UNKNOWN_ERROR';
  readonly status: number;
  readonly requestId?: string;
  readonly retryAfterSeconds?: number;

  constructor(options: {
    code: AuthApiError['code'];
    status?: number;
    requestId?: string;
    retryAfterSeconds?: number;
  }) {
    super(options.code);
    this.name = 'AuthApiError';
    this.code = options.code;
    this.status = options.status ?? 0;
    this.requestId = options.requestId;
    this.retryAfterSeconds = options.retryAfterSeconds;
  }
}

async function request<T>(path: string, init: RequestInit): Promise<T> {
  const controller = new AbortController();
  const timeoutId = window.setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);

  try {
    const response = await fetch(`${API_BASE_URL}${path}`, {
      ...init,
      credentials: 'include',
      cache: 'no-store',
      headers: {
        Accept: 'application/json',
        'Content-Type': 'application/json',
        ...init.headers,
      },
      signal: controller.signal,
    });

    const body = (await response.json().catch(() => ({}))) as
      | ApiEnvelope<T>
      | ApiErrorEnvelope;

    if (!response.ok || body.code !== 'OK') {
      const errorBody = body as ApiErrorEnvelope;
      const retryAfterHeader = Number(response.headers.get('Retry-After'));
      throw new AuthApiError({
        code: (errorBody.code ?? 'UNKNOWN_ERROR') as AuthApiError['code'],
        status: response.status,
        requestId: errorBody.requestId,
        retryAfterSeconds:
          errorBody.data?.retryAfterSeconds ??
          (Number.isFinite(retryAfterHeader) ? retryAfterHeader : undefined),
      });
    }

    return (body as ApiEnvelope<T>).data;
  } catch (error) {
    if (error instanceof AuthApiError) {
      throw error;
    }
    if (error instanceof DOMException && error.name === 'AbortError') {
      throw new AuthApiError({ code: 'TIMEOUT' });
    }
    throw new AuthApiError({ code: 'NETWORK_ERROR' });
  } finally {
    window.clearTimeout(timeoutId);
  }
}

export function createCaptcha(): Promise<CaptchaChallenge> {
  return request('/api/v1/auth/captchas', {
    method: 'POST',
    body: '{}',
  });
}

export function refreshCaptcha(captchaId: string): Promise<CaptchaChallenge> {
  return request(`/api/v1/auth/captchas/${encodeURIComponent(captchaId)}/refresh`, {
    method: 'POST',
    body: '{}',
  });
}

export function login(payload: LoginRequest): Promise<LoginResult> {
  return request('/api/v1/auth/login', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}
