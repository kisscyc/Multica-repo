import { delay, http, HttpResponse } from 'msw';

const CAPTCHA_IMAGE =
  'data:image/svg+xml;base64,' +
  btoa(
    '<svg xmlns="http://www.w3.org/2000/svg" width="112" height="40"><rect width="112" height="40" fill="#eef2f7"/><text x="21" y="28" font-size="23" font-family="sans-serif" fill="#1f2329">A7K9</text></svg>',
  );

function captchaResponse() {
  return HttpResponse.json({
    requestId: crypto.randomUUID(),
    code: 'OK',
    message: 'success',
    data: {
      captchaId: `cpt_${crypto.randomUUID()}`,
      imageData: CAPTCHA_IMAGE,
      expiresInSeconds: 120,
    },
  });
}

export const handlers = [
  http.post('/api/v1/auth/captchas', async () => {
    await delay(250);
    return captchaResponse();
  }),
  http.post('/api/v1/auth/captchas/:captchaId/refresh', async () => {
    await delay(250);
    return captchaResponse();
  }),
  http.post('/api/v1/auth/login', async ({ request }) => {
    const body = (await request.json()) as { captchaCode?: string; requestId?: string };
    await delay(500);

    if (body.captchaCode !== 'A7K9') {
      return HttpResponse.json(
        {
          requestId: body.requestId,
          code: 'AUTH_CAPTCHA_INVALID',
          message: 'invalid captcha',
          data: {},
        },
        { status: 400 },
      );
    }

    return HttpResponse.json({
      requestId: body.requestId,
      code: 'OK',
      message: 'success',
      data: {
        credentialType: 'cookie',
        expiresInSeconds: 28_800,
        user: { id: 'u_mock', displayName: 'Mock Operator' },
      },
    });
  }),
];
