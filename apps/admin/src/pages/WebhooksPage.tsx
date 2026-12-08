import React, { useEffect, useState } from 'react';
import { CopyOutlined, EyeOutlined, RedoOutlined } from '@ant-design/icons';
import { Button, Card, Drawer, Input, Select, Space, Table, Tag, message } from 'antd';
import { tradeApi } from '../api/tradeApi';
import type { ChannelWebhookLog } from '../types/trade';
import { CHANNEL_META, formatDateTime, getChannelTagStyle } from '../utils/format';

const PROCESS_META: Record<string, { label: string; color: string }> = {
  PROCESSED: { label: '已处理', color: 'success' },
  IGNORED_DUPLICATE: { label: '幂等忽略', color: 'default' },
  FAILED: { label: '处理失败', color: 'error' },
  RECEIVED: { label: '已接收', color: 'processing' },
};

export const WebhooksPage: React.FC = () => {
  const [rows, setRows] = useState<ChannelWebhookLog[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(false);
  const [filters, setFilters] = useState<{ channel?: string; processStatus?: string; orderNo?: string }>({});
  const [payloadView, setPayloadView] = useState<ChannelWebhookLog | null>(null);

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const res = await tradeApi.listWebhooks({ ...filters, page: targetPage, pageSize: 15 });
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

  const handleReplay = async (id: number) => {
    await tradeApi.replayWebhook(id);
    message.success('已触发回调事件重放');
    await load();
  };

  const formatPrettyPayload = (raw: string) => {
    try {
      return JSON.stringify(JSON.parse(raw), null, 2);
    } catch {
      return raw;
    }
  };

  const handleCopyPayload = async () => {
    if (!payloadView) return;
    await navigator.clipboard.writeText(formatPrettyPayload(payloadView.payload));
    message.success('已复制回调 JSON 报文');
  };

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <Card className="filter-card">
        <Space wrap>
          <Input.Search
            allowClear
            placeholder="关联订单号"
            style={{ width: 190 }}
            onSearch={(orderNo) => setFilters((f) => ({ ...f, orderNo }))}
          />
          <Select
            allowClear
            placeholder="来源渠道"
            style={{ width: 150 }}
            options={Object.entries(CHANNEL_META).map(([k, v]) => ({ label: v.label, value: k }))}
            onChange={(channel) => setFilters((f) => ({ ...f, channel }))}
          />
          <Select
            allowClear
            placeholder="处理状态"
            style={{ width: 140 }}
            options={Object.entries(PROCESS_META).map(([k, v]) => ({ label: v.label, value: k }))}
            onChange={(processStatus) => setFilters((f) => ({ ...f, processStatus }))}
          />
        </Space>
      </Card>

      <Card>
        <Table<ChannelWebhookLog>
          rowKey="id"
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
              title: '事件 ID',
              dataIndex: 'eventId',
              width: 210,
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
              title: '事件类型',
              dataIndex: 'eventType',
              render: (v: string) => <span className="mono-id">{v}</span>,
            },
            {
              title: '关联订单',
              dataIndex: 'orderNo',
              render: (v?: string) => (v ? <span className="mono-id">{v}</span> : '—'),
            },
            {
              title: '关联订阅',
              dataIndex: 'subscriptionNo',
              render: (v?: string) => (v ? <span className="mono-id">{v}</span> : '—'),
            },
            {
              title: '验签',
              dataIndex: 'verifyStatus',
              render: (v: string) => <Tag color={v === 'PASSED' ? 'success' : 'error'}>{v}</Tag>,
            },
            {
              title: '处理状态',
              dataIndex: 'processStatus',
              render: (v: string) => {
                const m = PROCESS_META[v] ?? { label: v, color: 'default' };
                return <Tag color={m.color}>{m.label}</Tag>;
              },
            },
            {
              title: '接收时间',
              dataIndex: 'receivedAt',
              render: (v: string) => <span className="num-tabular">{formatDateTime(v)}</span>,
            },
            {
              title: '操作',
              width: 170,
              render: (_, r) => (
                <Space>
                  <Button size="small" icon={<EyeOutlined />} onClick={() => setPayloadView(r)}>
                    报文
                  </Button>
                  {r.processStatus === 'FAILED' && (
                    <Button size="small" type="primary" ghost icon={<RedoOutlined />} onClick={() => void handleReplay(r.id)}>
                      重放
                    </Button>
                  )}
                </Space>
              ),
            },
          ]}
        />
      </Card>

      <Drawer
        title={
          <Space>
            <span>回调原始报文</span>
            <span className="mono-id" style={{ color: '#64748b' }}>
              {payloadView?.eventId ?? ''}
            </span>
          </Space>
        }
        open={Boolean(payloadView)}
        onClose={() => setPayloadView(null)}
        width={620}
        extra={
          <Button size="small" icon={<CopyOutlined />} onClick={() => void handleCopyPayload()}>
            复制报文
          </Button>
        }
      >
        {payloadView && (
          <Space direction="vertical" size={12} style={{ width: '100%' }}>
            {payloadView.errorMessage && <Tag color="error">错误信息：{payloadView.errorMessage}</Tag>}
            <pre className="json-viewer">{formatPrettyPayload(payloadView.payload)}</pre>
          </Space>
        )}
      </Drawer>
    </Space>
  );
};
