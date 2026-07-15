import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  scenarios: {
    login_vu_baseline: {
      executor: 'ramping-vus',
      stages: [
        { duration: '5m', target: 1000 },
        { duration: '15m', target: 1000 },
        { duration: '5m', target: 0 },
      ],
    },
  },
  thresholds: {
    'http_req_failed{kind:system}': ['rate<0.001'],
    'http_req_duration{endpoint:login}': ['p(95)<500', 'p(99)<1000'],
    'http_req_duration{endpoint:captcha}': ['p(95)<100', 'p(99)<200'],
  },
};

const baseUrl = __ENV.BASE_URL || 'http://localhost:8080';
const account = __ENV.LOGIN_ACCOUNT || 'perf-user';
const password = __ENV.LOGIN_PASSWORD || 'perf-password';
const captchaCode = __ENV.CAPTCHA_CODE;

if (!captchaCode) {
  throw new Error('CAPTCHA_CODE is required. Use an isolated perf profile with AUTH_PERF_CAPTCHA_CODE set to the same value.');
}

export default function () {
  const captcha = http.post(`${baseUrl}/api/v1/auth/captchas`, '{}', { tags: { endpoint: 'captcha' } });
  check(captcha, { 'captcha created': (r) => r.status === 200 });
  const captchaId = captcha.json('data.captchaId');
  const login = http.post(`${baseUrl}/api/v1/auth/login`, JSON.stringify({
    account,
    password,
    captchaId,
    captchaCode,
    rememberMe: false,
    requestId: `${__VU}-${__ITER}-${Date.now()}`,
  }), {
    headers: { 'Content-Type': 'application/json' },
    tags: { endpoint: 'login', kind: 'system' },
  });
  check(login, { 'login completed': (r) => r.status === 200 || r.status === 401 || r.status === 429 });
  sleep(3 + Math.random() * 2);
}
