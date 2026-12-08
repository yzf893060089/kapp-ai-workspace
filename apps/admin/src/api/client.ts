import axios from 'axios';
import { message } from 'antd';

interface ApiEnvelope<T> {
  code: string;
  message: string;
  data: T;
  timestamp: string;
}

const http = axios.create({
  baseURL: '/api',
  timeout: 15000,
});

http.interceptors.response.use(
  (response) => {
    const body = response.data as ApiEnvelope<unknown>;
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code !== 'OK') {
        const errMsg = body.message || '请求失败';
        message.error(errMsg);
        return Promise.reject(new Error(errMsg));
      }
      return body.data as never;
    }
    return response.data;
  },
  (error) => {
    const serverMsg = error?.response?.data?.message || error.message || '网络异常';
    message.error(serverMsg);
    return Promise.reject(new Error(serverMsg));
  },
);

export default http;
