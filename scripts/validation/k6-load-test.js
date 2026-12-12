import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '15s', target: 10 },
    { duration: '30s', target: 50 },
    { duration: '30s', target: 100 },
    { duration: '15s', target: 0 }
  ],
  thresholds: {
    http_req_duration: ['p(95)<500'],
    http_req_failed: ['rate<0.01']
  }
};

const BASE_URL = __ENV.ECHO_API_URL || 'http://localhost:8080';

export default function () {
  const health = http.get(`${BASE_URL}/actuator/health`);
  check(health, { 'health 200': (r) => r.status === 200 });

  const pubDiscovery = http.get(`${BASE_URL}/api/v1/discovery-intelligence/public/home`);
  check(pubDiscovery, {
    'public discovery ok or rate-limited cleanly': (r) => r.status === 200 || r.status === 429
  });
  sleep(0.5);
}
