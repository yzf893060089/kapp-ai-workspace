import React, { useEffect, useState } from 'react';
import { FastForwardOutlined, StopOutlined } from '@ant-design/icons';
import { Button, Card, Input, Modal, Popconfirm, Select, Space, Table, Tag, message } from 'antd';
import { tradeApi } from '../api/tradeApi';
import type { Subscription } from '../types/trade';
import {
  CHANNEL_META,
  PERIOD_TYPE_LABEL,
  SUB_STATUS_META,
  formatDateTime,
  formatYuan,
  getChannelTagStyle,
} from '../utils/format';

export const SubscriptionsPage: React.FC = () => {
  const [rows, setRows] = useState<Subscription[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(false);
  const [filters, setFilters] = useState<{ userId?: string; channel?: string; status?: string }>({});

  const [cancelTarget, setCancelTarget] = useState<Subscription | null>(null);
  const [cancelReason, setCancelReason] = useState('后台运营代客关闭自动续费');

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const res = await tradeApi.listSubscriptions({ ...filters, page: targetPage, pageSize: 15 });
      setRows(res.records);
      setTotal(res.total);
      setPage(res.page);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load(1);
  }, [filters]);

  const handleRenew = async (subscriptionNo: string) => {
    await tradeApi.simulateRenewal(subscriptionNo);
    message.success('已模拟执行自动续期扣款并顺延权益');
    await load();
  };

  const handleCancel = async () => {
    if (!cancelTarget) return;
    await tradeApi.cancelSubscription(cancelTarget.subscriptionNo, cancelReason);
    message.success('已关闭自动续费，当前周期权益仍保留至到期');
    setCancelTarget(null);
    await load();
  };

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <Card className="filter-card">
        <Space wrap>
          <Input.Search
            allowClear
            placeholder="用户 ID"
            style={{ width: 180 }}
            onSearch={(userId) => setFilters((f) => ({ ...f, userId }))}
          />
          <Select
            allowClear
            placeholder="订阅渠道"
            style={{ width: 150 }}
            options={Object.entries(CHANNEL_META).map(([k, v]) => ({ label: v.label, value: k }))}
            onChange={(channel) => setFilters((f) => ({ ...f, channel }))}
          />
          <Select
            allowClear
            placeholder="订阅状态"
            style={{ width: 150 }}
            options={Object.entries(SUB_STATUS_META).map(([k, v]) => ({ label: v.label, value: k }))}
            onChange={(status) => setFilters((f) => ({ ...f, status }))}
          />
        </Space>
      </Card>

      <Card>
        <Table<Subscription>
          rowKey="subscriptionNo"
          loading={loading}
          dataSource={rows}
          pagination={{
            current: page,
            pageSize: 15,
            total,
            onChange: (p) => void load(p),
          }}
          columns={[
            {
              title: '订阅单号',
              dataIndex: 'subscriptionNo',
              width: 195,
              render: (v: string) => <span className="mono-id">{v}</span>,
            },
            {
              title: '用户 ID',
              dataIndex: 'userId',
              render: (v: string) => <span className="mono-id">{v}</span>,
            },
            {
              title: '套餐 / 周期',
              render: (_, r) => (
                <span style={{ fontWeight: 500 }}>
                  {r.planName} ({PERIOD_TYPE_LABEL[r.periodType] ?? r.periodType})
                </span>
              ),
            },
            {
              title: '渠道 / 协议号',
              render: (_, r) => {
                const cm = CHANNEL_META[r.channel] ?? { label: r.channel, color: 'default' };
                return (
                  <Space direction="vertical" size={2}>
                    <Tag style={getChannelTagStyle(r.channel)}>{cm.label}</Tag>
                    <span className="mono-id" style={{ fontSize: 11, color: '#64748b' }}>
                      {r.externalAgreementNo}
                    </span>
                  </Space>
                );
              },
            },
            {
              title: '续费金额',
              dataIndex: 'renewPriceCents',
              align: 'right',
              render: (v: number) => <span className="price-amount">{formatYuan(v)}</span>,
            },
            {
              title: '已续期次数',
              dataIndex: 'renewalCount',
              align: 'center',
              render: (v: number) => <Tag color={v > 0 ? 'processing' : 'default'}>{v} 次</Tag>,
            },
            {
              title: '当前周期截止',
              dataIndex: 'currentPeriodEnd',
              render: (v: string) => <span className="num-tabular">{formatDateTime(v)}</span>,
            },
            {
              title: '状态',
              dataIndex: 'status',
              render: (v: string) => {
                const sm = SUB_STATUS_META[v] ?? { label: v, color: 'default' };
                return <Tag color={sm.color}>{sm.label}</Tag>;
              },
            },
            {
              title: '操作',
              width: 220,
              render: (_, r) => (
                <Space>
                  {r.status === 'ACTIVE' && r.autoRenewEnabled === 1 && (
                    <>
                      <Popconfirm
                        title="模拟触发一次周期自动续费扣款？"
                        onConfirm={() => void handleRenew(r.subscriptionNo)}
                      >
                        <Button size="small" type="primary" ghost icon={<FastForwardOutlined />}>
                          模拟续期
                        </Button>
                      </Popconfirm>
                      <Button size="small" danger icon={<StopOutlined />} onClick={() => setCancelTarget(r)}>
                        关闭续费
                      </Button>
                    </>
                  )}
                </Space>
              ),
            },
          ]}
        />
      </Card>

      <Modal
        title={`关闭自动续费：${cancelTarget?.subscriptionNo ?? ''}`}
        open={Boolean(cancelTarget)}
        onCancel={() => setCancelTarget(null)}
        onOk={() => void handleCancel()}
      >
        <p style={{ color: '#475569' }}>
          关闭后将解除（或标记取消）渠道自动扣款协议，用户当前已支付周期的会员权益会保留至到期。
        </p>
        <Input value={cancelReason} onChange={(e) => setCancelReason(e.target.value)} placeholder="请输入关闭原因" />
      </Modal>
    </Space>
  );
};
