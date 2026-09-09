import { describe, it, expect } from 'vitest';
import { AxiosError, AxiosHeaders } from 'axios';
import { isNetworkError, extractErrorMessage } from './apiClient';

describe('apiClient interceptor helpers', () => {
  it('treats a response-less axios error as a network error', () => {
    const err = new AxiosError('Network Error');
    expect(isNetworkError(err)).toBe(true);
  });

  it('does not treat an HTTP error response as a network error', () => {
    const err = new AxiosError('Unauthorized', '401', undefined, null, {
      status: 401,
      data: { message: 'Token expired' },
      statusText: 'Unauthorized',
      headers: new AxiosHeaders(),
      config: { headers: new AxiosHeaders() },
    });
    expect(isNetworkError(err)).toBe(false);
  });

  it('extracts a backend-provided error message', () => {
    const err = new AxiosError('Request failed', '403', undefined, null, {
      status: 403,
      data: { message: 'Insufficient role' },
      statusText: 'Forbidden',
      headers: new AxiosHeaders(),
      config: { headers: new AxiosHeaders() },
    });
    expect(extractErrorMessage(err)).toBe('Insufficient role');
  });

  it('falls back to a default message when none is provided', () => {
    expect(extractErrorMessage(null, 'default msg')).toBe('default msg');
  });
});
