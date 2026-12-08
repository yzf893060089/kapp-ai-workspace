import React, { useEffect, useState } from 'react';
import { Card, Input, Select, Space, Table, Tag } from 'antd';
import { tradeApi } from '../api/tradeApi';
import type { RefundOrder } from '../types/trade';
import { CHANNEL_META, formatDateTime, formatYuan, getChannelTagStyle } from '../utils/format';

const REFUND_STATUS_META: Record<string, { label: string; color: string }> = {
  PENDING: { label: '处理中', color: 'processing' },
  SUCCESS: { label: '退款成功', color: 'success' },
  FAILED: { label: '退款失败', color: 'error' },
};

export const RefundsPage: React.FC = () => {
  const [rows, setRows] = useState<RefundOrder[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(false);
  const [filters, setFilters] = useState<{ orderNo?: string; channel?: string; refundStatus?: string }>({});

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const res = await tradeApi.listRefunds({ ...filters, page: targetPage, pageSize: 15 });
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

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <Card className="filter-card">
        <Space wrap>
          <Input.Search
            allowClear
            placeholder="关联订单号"
            style={{ width: 200 }}
            onSearch={(orderNo) => setFilters((f) => ({ ...f, orderNo }))}
          />
          <Select
            allowClear
            placeholder="支付渠道"
            style={{ width: 150 }}
            options={Object.entries(CHANNEL_META).map(([k, v]) => ({ label: v.label, value: k }))}
            onChange={(channel) => setFilters((f) => ({ ...f, channel }))}
          />
          <Select
            allowClear
            placeholder="退款状态"
            style={{ width: 140 }}
            options={Object.entries(REFUND_STATUS_META).map(([k, v]) => ({ label: v.label, value: k }))}
            onChange={(refundStatus) => setFilters((f) => ({ ...f, refundStatus }))}
          />
        </Space>
      </Card>

      <Card>
        <Table<RefundOrder>
          rowKey="refundNo"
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
              title: '退款单号',
              dataIndex: 'refundNo',
              width: 190,
              render: (v: string) => <span className="mono-id">{v}</span>,
            },
            {
              title: '原交易订单号',
              dataIndex: 'orderNo',
              width: 195,
              render: (v: string) => <span className="mono-id">{v}</span>,
            },
            {
              title: '渠道',
              dataIndex: 'channel',
              render: (v: string) => {
                const m = CHANNEL_META[v] ?? { label: v, color: 'default' };
                return <Tag style={getChannelTagStyle(v)}>{m.label}</Tag>;
              },
            },
            {
              title: '退款金额',
              dataIndex: 'refundAmountCents',
              align: 'right',
              render: (v: number) => <span className="price-amount">{formatYuan(v)}</span>,
            },
            {
              title: '回收权益',
              dataIndex: 'revokeEntitlement',
              render: (v: number) => (v === 1 ? <Tag color="volcano">已回收</Tag> : <Tag>不回收</Tag>),
            },
            {
              title: '状态',
              dataIndex: 'refundStatus',
              render: (v: string) => {
                const m = REFUND_STATUS_META[v] ?? { label: v, color: 'default' };
                return <Tag color={m.color}>{m.label}</Tag>;
              },
            },
            { title: '退款原因', dataIndex: 'reason' },
            { title: '操作人', dataIndex: 'operator' },
            {
              title: '退款时间',
              dataIndex: 'refundedAt',
              render: (v: string) => <span className="num-tabular">{formatDateTime(v)}</span>,
            },
          ]}
        />
      </Card>
    </Space>
  );
};
