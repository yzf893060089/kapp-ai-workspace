import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { ConfigProvider } from 'antd';
import zhCN from 'antd/locale/zh_CN';
import App from './App';
import './index.css';

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ConfigProvider
      locale={zhCN}
      theme={{
        token: {
          colorPrimary: '#4f46e5',
          colorInfo: '#4f46e5',
          colorSuccess: '#10b981',
          colorWarning: '#f59e0b',
          colorError: '#ef4444',
          colorBgLayout: '#f6f8fb',
          colorBorderSecondary: '#e5e7eb',
          borderRadius: 10,
          fontFamily:
            "'Inter', -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif",
        },
        components: {
          Card: {
            borderRadiusLG: 14,
            paddingLG: 20,
          },
          Table: {
            headerBg: '#f8fafc',
            headerColor: '#475569',
            rowHoverBg: '#f8faff',
            borderColor: '#f1f5f9',
            headerSplitColor: 'transparent',
          },
          Button: {
            controlHeight: 34,
            borderRadius: 8,
          },
          Input: {
            borderRadius: 8,
          },
          Select: {
            borderRadius: 8,
          },
          Menu: {
            darkItemBg: '#0f172a',
            darkSubMenuItemBg: '#0f172a',
            darkItemColor: '#94a3b8',
            darkItemHoverColor: '#f8fafc',
            darkItemHoverBg: 'rgba(255, 255, 255, 0.06)',
            darkItemSelectedColor: '#ffffff',
            darkItemSelectedBg: 'rgba(99, 102, 241, 0.24)',
            itemBorderRadius: 8,
            darkGroupTitleColor: '#64748b',
          },
          Tag: {
            borderRadiusSM: 6,
          },
        },
      }}
    >
      <App />
    </ConfigProvider>
  </StrictMode>,
);
