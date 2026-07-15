import { beforeEach, describe, expect, it, vi } from 'vitest';
import { createCaptcha, login } from '@/api/auth';

describe('auth api', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  it('requests a captcha without browser caching', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({
          requestId: 'req-1',
          code: 'OK',
          message: 'success',
          data: { captchaId: 'cpt-1', imageData: 'data:image/png;base64,abc', expiresInSeconds: 120 },
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } },
      ),
    );

    await expect(createCaptcha()).resolves.toMatchObject({ captchaId: 'cpt-1' });
    expect(fetchMock).toHaveBeenCalledWith(
      '/api/v1/auth/captchas',
      expect.objectContaining({ method: 'POST', credentials: 'include', cache: 'no-store' }),
    );
  });

  it('maps a rate limit response without exposing the server message', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({
          requestId: 'req-2',
          code: 'RATE_LIMITED',
          message: 'internal detail',
          data: { retryAfterSeconds: 30 },
        }),
        { status: 429, headers: { 'Content-Type': 'application/json' } },
      ),
    );

    const result = login({
      account: 'operator01',
      password: 'password123',
      captchaId: 'cpt-1',
      captchaCode: 'A7K9',
      rememberMe: false,
      requestId: 'req-2',
    });

    await expect(result).rejects.toMatchObject({
      code: 'RATE_LIMITED',
      status: 429,
      retryAfterSeconds: 30,
    });
  });
});
