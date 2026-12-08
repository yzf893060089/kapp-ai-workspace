import React, { useEffect, useState } from 'react';
import {
  ArrowRightOutlined,
  CheckCircleOutlined,
  DollarOutlined,
  ReloadOutlined,
  RollbackOutlined,
  SyncOutlined,
} from '@ant-design/icons';
import { Button, Card, Col, Progress, Row, Space, Table, Tag } from 'antd';
import { useNavigate } from 'react-router-dom';
import { tradeApi } from '../api/tradeApi';
import type { DashboardOverview, TradeOrder } from '../types/trade';
import {
  BILLING_MODE_META,
  CHANNEL_META,
  ORDER_STATUS_META,
  formatDateTime,
  formatYuan,
  getChannelTagStyle,
} from '../utils/format';

export const DashboardPage: React.FC = () => {
  const [data, setData] = useState<DashboardOverview | null>(null);
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  const load = async () => {
    setLoading(true);
    try {
      const res = await tradeApi.getDashboardOverview();
      setData(res);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const summary = data?.summary;
  const totalOrders = Number(summary?.totalOrders ?? 0);
  const paidOrders = Number(summary?.paidOrders ?? 0);
  const totalGmv = Number(summary?.totalGmvCents ?? 0);
  const totalRefund = Number(summary?.totalRefundCents ?? 0);
  const activeSubs = Number(summary?.activeSubscriptions ?? 0);
  const activeVip = Number(summary?.activeVipUsers ?? 0);
  const payRate = totalOrders > 0 ? Math.round((paidOrders / totalOrders) * 100) : 0;

  return (
    <Space direction="vertical" size={20} style={{ width: '100%' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <span style={{ fontSize: 13, color: '#64748b' }}>
          数据统计口径包含支付宝、微信支付、Apple IAP 与 Google Play 全部已入账交易
        </span>
        <Button icon={<ReloadOutlined />} onClick={() => void load()} loading={loading}>
          刷新概览
        </Button>
      </div>

      <Row gutter={[16, 16]}>
        <Col xs={24} sm={12} lg={6}>
          <Card className="kpi-card" loading={loading}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
              <div>
                <div style={{ fontSize: 13, color: '#64748b', marginBottom: 8 }}>累计成交额（GMV）</div>
                <div className="kpi-value">{formatYuan(totalGmv)}</div>
              </div>
              <div className="kpi-icon" style={{ background: '#eef2ff', color: '#4f46e5' }}>
                <DollarOutlined />
              </div>
            </div>
            <div className="kpi-sub">已成功支付 {paidOrders} 笔交易订单</div>
          </Card>
        </Col>

        <Col xs={24} sm={12} lg={6}>
          <Card className="kpi-card" loading={loading}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
              <div>
                <div style={{ fontSize: 13, color: '#64748b', marginBottom: 8 }}>支付转化率</div>
                <div className="kpi-value">{payRate}%</div>
              </div>
              <div className="kpi-icon" style={{ background: '#ecfdf5', color: '#10b981' }}>
                <CheckCircleOutlined />
              </div>
            </div>
            <div className="kpi-sub">
              成交 {paidOrders} 单 / 总创建 {totalOrders} 单
            </div>
          </Card>
        </Col>

        <Col xs={24} sm={12} lg={6}>
          <Card className="kpi-card" loading={loading}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
              <div>
                <div style={{ fontSize: 13, color: '#64748b', marginBottom: 8 }}>活跃连续包期订阅</div>
                <div className="kpi-value">{activeSubs}</div>
              </div>
              <div className="kpi-icon" style={{ background: '#f5f3ff', color: '#7c3aed' }}>
                <SyncOutlined />
              </div>
            </div>
            <div className="kpi-sub">当前有效 VIP 会员 {activeVip} 人</div>
          </Card>
        </Col>

        <Col xs={24} sm={12} lg={6}>
          <Card className="kpi-card" loading={loading}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
              <div>
                <div style={{ fontSize: 13, color: '#64748b', marginBottom: 8 }}>累计退款金额</div>
                <div className="kpi-value" style={{ color: '#dc2626' }}>
                  {formatYuan(totalRefund)}
                </div>
              </div>
              <div className="kpi-icon" style={{ background: '#fef2f2', color: '#ef4444' }}>
                <RollbackOutlined />
              </div>
            </div>
            <div className="kpi-sub">支持原路退款与权益天数逆向回收</div>
          </Card>
        </Col>
      </Row>

      <Row gutter={[16, 16]}>
        <Col xs={24} lg={12}>
          <Card title="四渠道成交分布" loading={loading} style={{ height: '100%' }}>
            <Space direction="vertical" size={18} style={{ width: '100%' }}>
              {(data?.channelBreakdown ?? []).map((item) => {
                const meta = CHANNEL_META[item.channel] ?? {
                  label: item.channel,
                  color: 'default',
                  hex: '#4f46e5',
                };
                const amount = Number(item.amountCents ?? 0);
                const percent = totalGmv > 0 ? Math.round((amount / totalGmv) * 100) : 0;
                return (
                  <div key={item.channel}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                      <Space size={10}>
                        <Tag style={getChannelTagStyle(item.channel)}>{meta.label}</Tag>
                        <span style={{ fontSize: 13, color: '#64748b' }}>{item.paidCount} 笔成交</span>
                      </Space>
                      <Space size={10}>
                        <span style={{ fontSize: 12, color: '#94a3b8' }}>{percent}%</span>
                        <span className="price-amount">{formatYuan(amount)}</span>
                      </Space>
                    </div>
                    <Progress percent={percent} showInfo={false} strokeColor={meta.hex} trailColor="#f1f5f9" size="small" />
                  </div>
                );
              })}
            </Space>
          </Card>
        </Col>

        <Col xs={24} lg={12}>
          <Card title="会员卡商品销售分布" loading={loading} style={{ height: '100%' }}>
            <Table
              size="small"
              rowKey="planCode"
              pagination={false}
              dataSource={data?.planBreakdown ?? []}
              columns={[
                {
                  title: '商品名称',
                  dataIndex: 'planName',
                  render: (v: string, row: { planCode: string }) => (
                    <div>
                      <div style={{ fontWeight: 500, color: '#0f172a' }}>{v}</div>
                      <div className="mono-id" style={{ fontSize: 11, color: '#94a3b8' }}>
                        {row.planCode}
                      </div>
                    </div>
                  ),
                },
                {
                  title: '计费模式',
                  dataIndex: 'billingMode',
                  render: (v: string) => {
                    const m = BILLING_MODE_META[v] ?? { label: v, color: 'default' };
                    return <Tag color={m.color}>{m.label}</Tag>;
                  },
                },
                {
                  title: '成交笔数',
                  dataIndex: 'paidCount',
                  align: 'right',
                  render: (v: number) => <span className="num-tabular">{v} 笔</span>,
                },
                {
                  title: '成交金额',
                  dataIndex: 'amountCents',
                  align: 'right',
                  render: (v: number) => <span className="price-amount">{formatYuan(Number(v))}</span>,
                },
              ]}
            />
          </Card>
        </Col>
      </Row>

      <Card
        title="最近交易订单"
        loading={loading}
        extra={
          <Button type="link" icon={<ArrowRightOutlined />} iconPosition="end" onClick={() => navigate('/orders')}>
            查看全部订单
          </Button>
        }
      >
        <Table<TradeOrder>
          size="small"
          rowKey="orderNo"
          pagination={false}
          dataSource={data?.recentOrders ?? []}
          columns={[
            {
              title: '订单号',
              dataIndex: 'orderNo',
              width: 200,
              render: (v: string) => <span className="mono-id">{v}</span>,
            },
            {
              title: '用户',
              render: (_, r) => (
                <span>
                  {r.userNickname || r.userId}{' '}
                  <span className="mono-id" style={{ color: '#94a3b8' }}>
                    ({r.userId})
                  </span>
                </span>
              ),
            },
            { title: '会员卡', dataIndex: 'planName' },
            {
              title: '支付渠道',
              dataIndex: 'channel',
              render: (v: string) => {
                const m = CHANNEL_META[v] ?? { label: v, color: 'default' };
                return <Tag style={getChannelTagStyle(v)}>{m.label}</Tag>;
              },
            },
            {
              title: '金额',
              dataIndex: 'amountCents',
              align: 'right',
              render: (v: number) => <span className="price-amount">{formatYuan(v)}</span>,
            },
            {
              title: '状态',
              dataIndex: 'orderStatus',
              render: (v: string) => {
                const m = ORDER_STATUS_META[v] ?? { label: v, color: 'default' };
                return <Tag color={m.color}>{m.label}</Tag>;
              },
            },
            {
              title: '创建时间',
              dataIndex: 'createdAt',
              render: (v: string) => <span className="num-tabular">{formatDateTime(v)}</span>,
            },
          ]}
        />
      </Card>
    </Space>
  );
};
