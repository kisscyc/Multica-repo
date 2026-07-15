export type AuthErrorCode =
  | 'VALIDATION_ERROR'
  | 'AUTH_CAPTCHA_INVALID'
  | 'AUTH_CAPTCHA_EXPIRED'
  | 'AUTH_INVALID_CREDENTIALS'
  | 'AUTH_ACCOUNT_DISABLED'
  | 'AUTH_REQUEST_IN_PROGRESS'
  | 'AUTH_ACCOUNT_LOCKED'
  | 'RATE_LIMITED'
  | 'SYSTEM_ERROR'
  | 'AUTH_DEPENDENCY_UNAVAILABLE';

export interface ApiEnvelope<T> {
  requestId: string;
  code: 'OK';
  message: string;
  data: T;
}

export interface ApiErrorEnvelope {
  requestId?: string;
  code?: AuthErrorCode | string;
  message?: string;
  data?: {
    retryAfterSeconds?: number;
  };
}

export interface CaptchaChallenge {
  captchaId: string;
  imageData: string;
  expiresInSeconds: number;
}

export interface LoginRequest {
  account: string;
  password: string;
  captchaId: string;
  captchaCode: string;
  rememberMe: false;
  requestId: string;
}

export interface LoginResult {
  credentialType: 'cookie';
  expiresInSeconds: number;
  user: {
    id: string;
    displayName: string;
  };
}
