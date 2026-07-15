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

export default function () {
  const captcha = http.post(`${baseUrl}/api/v1/auth/captchas`, '{}', { tags: { endpoint: 'captcha' } });
  check(captcha, { 'captcha created': (r) => r.status === 200 });
  // A production run injects isolated account/captcha fixtures; never generate real credentials here.
  sleep(3 + Math.random() * 2);
}
