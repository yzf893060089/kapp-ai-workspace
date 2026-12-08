import React, { useState } from 'react';
import {
  ApiOutlined,
  AuditOutlined,
  CrownOutlined,
  DashboardOutlined,
  OrderedListOutlined,
  RollbackOutlined,
  SettingOutlined,
  SyncOutlined,
  UserOutlined,
} from '@ant-design/icons';
import { Avatar, Layout, Menu, Space, Typography } from 'antd';
import type { MenuProps } from 'antd';
import { useLocation, useNavigate } from 'react-router-dom';

const { Header, Sider, Content } = Layout;

interface PageRouteMeta {
  key: string;
  label: string;
  subtitle: string;
}

const PAGE_META: PageRouteMeta[] = [
  { key: '/', label: '交易概览', subtitle: '实时掌握会员卡营收、四渠道分布与活跃连续包期趋势' },
  { key: '/plans', label: '会员卡商品', subtitle: '管理普通卡与连续包期卡定价及四支付渠道 SKU 映射' },
  { key: '/orders', label: '交易订单', subtitle: '全渠道收单台账、支付流水追踪、沙箱模拟与退款入口' },
  { key: '/subscriptions', label: '连续包期订阅', subtitle: '自动续费协议管理、模拟续期扣款与解约控制' },
  { key: '/entitlements', label: '会员权益台账', subtitle: '用户 VIP 有效期、累计发放天数与最近关联订单查询' },
  { key: '/refunds', label: '退款管理', subtitle: '全额/部分退款记录与会员权益逆向回收审计' },
  { key: '/channels', label: '支付渠道配置', subtitle: '支付宝、微信支付、Apple IAP 与 Google Play 网关开关' },
  { key: '/webhooks', label: '回调审计日志', subtitle: '四渠道异步通知验签记录、幂等去重与失败事件重放' },
];

const MENU_ITEMS: MenuProps['items'] = [
  {
    type: 'group',
    label: '总览',
    children: [{ key: '/', icon: <DashboardOutlined />, label: '交易概览' }],
  },
  {
    type: 'group',
    label: '商品与订单',
    children: [
      { key: '/plans', icon: <CrownOutlined />, label: '会员卡商品' },
      { key: '/orders', icon: <OrderedListOutlined />, label: '交易订单' },
      { key: '/subscriptions', icon: <SyncOutlined />, label: '连续包期订阅' },
      { key: '/entitlements', icon: <AuditOutlined />, label: '会员权益台账' },
    ],
  },
  {
    type: 'group',
    label: '财务与通道',
    children: [
      { key: '/refunds', icon: <RollbackOutlined />, label: '退款管理' },
      { key: '/channels', icon: <SettingOutlined />, label: '支付渠道配置' },
      { key: '/webhooks', icon: <ApiOutlined />, label: '回调审计日志' },
    ],
  },
];

export const AdminLayout: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [collapsed, setCollapsed] = useState(false);
  const navigate = useNavigate();
  const location = useLocation();

  const currentMeta = PAGE_META.find((m) => m.key === location.pathname) ?? PAGE_META[0];

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider
        collapsible
        collapsed={collapsed}
        onCollapse={setCollapsed}
        width={240}
        theme="dark"
        style={{
          background: '#0f172a',
          borderRight: '1px solid rgba(255, 255, 255, 0.06)',
          position: 'sticky',
          top: 0,
          height: '100vh',
          overflow: 'auto',
        }}
      >
        <div
          style={{
            height: 64,
            padding: collapsed ? '0 16px' : '0 20px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: collapsed ? 'center' : 'flex-start',
            gap: 12,
            borderBottom: '1px solid rgba(255, 255, 255, 0.07)',
          }}
        >
          <div
            style={{
              width: 34,
              height: 34,
              borderRadius: 9,
              background: 'linear-gradient(135deg, #6366f1 0%, #4f46e5 55%, #4338ca 100%)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              color: '#fff',
              fontWeight: 700,
              fontSize: 16,
              boxShadow: '0 4px 12px rgba(79, 70, 229, 0.45)',
              flexShrink: 0,
            }}
          >
            K
          </div>
          {!collapsed && (
            <div style={{ lineHeight: 1.25 }}>
              <div style={{ color: '#f8fafc', fontWeight: 600, fontSize: 15, letterSpacing: 0.2 }}>
                Kapp 交易中心
              </div>
              <div style={{ color: '#64748b', fontSize: 11 }}>Membership Console</div>
            </div>
          )}
        </div>

        <div style={{ padding: '10px 8px' }}>
          <Menu
            theme="dark"
            mode="inline"
            selectedKeys={[currentMeta.key]}
            items={MENU_ITEMS}
            onClick={({ key }) => navigate(key)}
            style={{ background: 'transparent', borderRight: 0 }}
          />
        </div>

        {!collapsed && (
          <div
            style={{
              margin: '12px 16px 56px',
              padding: '12px 14px',
              borderRadius: 10,
              background: 'rgba(255, 255, 255, 0.04)',
              border: '1px solid rgba(255, 255, 255, 0.06)',
            }}
          >
            <div style={{ fontSize: 12, fontWeight: 600, color: '#e2e8f0', marginBottom: 4 }}>四渠道统一收单</div>
            <div style={{ fontSize: 11, color: '#94a3b8', lineHeight: 1.5 }}>
              支付宝 · 微信支付 · Apple IAP · Google Play
            </div>
          </div>
        )}
      </Sider>

      <Layout style={{ background: '#f6f8fb' }}>
        <Header
          style={{
            position: 'sticky',
            top: 0,
            zIndex: 20,
            height: 64,
            lineHeight: 'normal',
            padding: '0 28px',
            background: 'rgba(255, 255, 255, 0.86)',
            backdropFilter: 'blur(12px)',
            borderBottom: '1px solid rgba(15, 23, 42, 0.07)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
          }}
        >
          <div style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
            <Typography.Title level={5} style={{ margin: 0, fontSize: 16, fontWeight: 600, color: '#0f172a' }}>
              {currentMeta.label}
            </Typography.Title>
            <span style={{ fontSize: 12, color: '#64748b' }}>{currentMeta.subtitle}</span>
          </div>

          <Space size={14}>
            <div
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                gap: 8,
                padding: '5px 12px',
                borderRadius: 999,
                background: '#ecfdf5',
                border: '1px solid #a7f3d0',
                fontSize: 12,
                fontWeight: 500,
                color: '#047857',
              }}
            >
              <span className="pulse-dot" />
              沙箱联调就绪
            </div>
            <Space size={8}>
              <Avatar size={30} icon={<UserOutlined />} style={{ backgroundColor: '#4f46e5' }} />
              <span style={{ fontSize: 13, fontWeight: 500, color: '#334155' }}>运营管理员</span>
            </Space>
          </Space>
        </Header>

        <Content style={{ padding: '24px 28px', width: '100%' }}>
          <div style={{ maxWidth: 1480, margin: '0 auto' }}>{children}</div>
        </Content>
      </Layout>
    </Layout>
  );
};
