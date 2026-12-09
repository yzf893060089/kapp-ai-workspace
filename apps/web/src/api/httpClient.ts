import axios, { AxiosHeaders, type AxiosInstance } from 'axios';
import { useSessionStore } from '../store/useSessionStore';
import type { ApiResponse } from '../types/trade';

export const WEB_CLIENT_PLATFORM = 'WEB';

export class TradeApiError extends Error {
  public readonly code: string;
  public readonly status?: number;

  constructor(message: string, code = 'API_ERROR', status?: number) {
    super(message);
    this.name = 'TradeApiError';
    this.code = code;
    this.status = status;
  }
}

export const httpClient: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
});

httpClient.interceptors.request.use((config) => {
  const { userId, userNickname } = useSessionStore.getState();
  const headers = AxiosHeaders.from(config.headers);
  headers.set('X-Client-Platform', WEB_CLIENT_PLATFORM);
  if (userId) {
    headers.set('X-User-Id', userId);
  }
  if (userNickname) {
    // Encode Unicode nicknames so browser XHR/Fetch headers remain strictly ISO-8859-1 safe.
    headers.set('X-User-Nickname', encodeURIComponent(userNickname));
  }
  config.headers = headers;
  return config;
});

httpClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (axios.isAxiosError(error)) {
      const payload = error.response?.data as Partial<ApiResponse<unknown>> | undefined;
      if (payload?.message) {
        return Promise.reject(
          new TradeApiError(payload.message, payload.code || 'BUSINESS_ERROR', error.response?.status),
        );
      }
      if (!error.response) {
        return Promise.reject(
          new TradeApiError(
            '无法连接到交易后端服务，请确认 apps/server（8080 端口）已启动',
            'NETWORK_ERROR',
          ),
        );
      }
      return Promise.reject(
        new TradeApiError(`服务异常（HTTP ${error.response.status}）`, 'HTTP_ERROR', error.response.status),
      );
    }
    return Promise.reject(new TradeApiError((error as Error).message || '请求失败'));
  },
);

export function unwrapApiResponse<T>(envelope: ApiResponse<T>): T {
  if (envelope.code !== 'OK') {
    throw new TradeApiError(envelope.message || '业务处理失败', envelope.code);
  }
  if (envelope.data === null || envelope.data === undefined) {
    throw new TradeApiError('服务端返回空数据', 'EMPTY_DATA');
  }
  return envelope.data;
}
