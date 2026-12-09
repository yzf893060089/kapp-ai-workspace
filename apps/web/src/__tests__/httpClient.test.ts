import { AxiosHeaders, type InternalAxiosRequestConfig } from 'axios';
import { describe, expect, it } from 'vitest';
import { httpClient, WEB_CLIENT_PLATFORM } from '../api/httpClient';
import { useSessionStore } from '../store/useSessionStore';

describe('httpClient request interceptor', () => {
  it('injects WEB platform header, userId, and ISO-8859-1 safe URI-encoded Chinese nickname', async () => {
    useSessionStore.getState().switchUser('u_web_test_01', '运动达人');

    const handlers = (
      httpClient.interceptors.request as unknown as {
        handlers: Array<{
          fulfilled?: (cfg: InternalAxiosRequestConfig) => InternalAxiosRequestConfig;
        }>;
      }
    ).handlers;
    const interceptor = handlers.find((h) => h.fulfilled)?.fulfilled;
    expect(interceptor).toBeDefined();

    const result = interceptor!({
      headers: new AxiosHeaders(),
    } as InternalAxiosRequestConfig);

    expect(result.headers.get('X-Client-Platform')).toBe(WEB_CLIENT_PLATFORM);
    expect(result.headers.get('X-User-Id')).toBe('u_web_test_01');
    expect(result.headers.get('X-User-Nickname')).toBe(encodeURIComponent('运动达人'));
  });
});
