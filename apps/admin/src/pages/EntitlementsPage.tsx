import React, { useEffect, useState } from 'react';
import { Card, Input, Select, Space, Table, Tag } from 'antd';
import { tradeApi } from '../api/tradeApi';
import type { UserEntitlement } from '../types/trade';
import { ENTITLEMENT_STATUS_META, formatDateTime } from '../utils/format';

export const EntitlementsPage: React.FC = () => {
  const [rows, setRows] = useState<UserEntitlement[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(false);
  const [filters, setFilters] = useState<{ userId?: string; status?: string }>({});

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const res = await tradeApi.listEntitlements({ ...filters, page: targetPage, pageSize: 15 });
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
            placeholder="搜索用户 ID"
            style={{ width: 200 }}
            onSearch={(userId) => setFilters((f) => ({ ...f, userId }))}
          />
          <Select
            allowClear
            placeholder="权益状态"
            style={{ width: 150 }}
            options={Object.entries(ENTITLEMENT_STATUS_META).map(([k, v]) => ({ label: v.label, value: k }))}
            onChange={(status) => setFilters((f) => ({ ...f, status }))}
          />
        </Space>
      </Card>

      <Card>
        <Table<UserEntitlement>
          rowKey="userId"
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
              title: '用户 ID',
              dataIndex: 'userId',
              render: (v: string) => <span className="mono-id">{v}</span>,
            },
            {
              title: 'VIP 等级',
              dataIndex: 'vipLevel',
              render: (v: string) => <Tag color="gold">{v}</Tag>,
            },
            {
              title: '权益状态',
              dataIndex: 'status',
              render: (v: string) => {
                const m = ENTITLEMENT_STATUS_META[v] ?? { label: v, color: 'default' };
                return <Tag color={m.color}>{m.label}</Tag>;
              },
            },
            {
              title: '生效开始时间',
              dataIndex: 'effectiveStartAt',
              render: (v: string) => <span className="num-tabular">{formatDateTime(v)}</span>,
            },
            {
              title: '生效截止时间',
              dataIndex: 'effectiveEndAt',
              render: (v: string) => <span className="num-tabular">{formatDateTime(v)}</span>,
            },
            {
              title: '累计发放天数',
              dataIndex: 'totalDaysGranted',
              align: 'right',
              render: (v: number) => <span className="price-amount">{v} 天</span>,
            },
            {
              title: '最近关联订单',
              dataIndex: 'lastOrderNo',
              render: (v?: string) => (v ? <span className="mono-id">{v}</span> : '—'),
            },
          ]}
        />
      </Card>
    </Space>
  );
};
