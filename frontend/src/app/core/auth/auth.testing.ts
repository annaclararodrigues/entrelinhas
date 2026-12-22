import { Session } from './auth.models';

export const AUTH_URL = '/api/auth';
export const UNAUTHORIZED = { status: 401, statusText: 'Unauthorized' };

export function sessionWith(accessToken: string): Session {
  return {
    accessToken,
    tokenType: 'Bearer',
    expiresIn: 3600,
    reader: {
      id: '5b3c1f0e-0000-4000-8000-000000000001',
      name: 'Anna',
      email: 'anna@example.com',
      createdAt: '2026-12-21T12:00:00Z',
    },
  };
}
