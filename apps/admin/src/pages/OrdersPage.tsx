import React, { useEffect, useState } from 'react';
import { ExperimentOutlined, EyeOutlined, RollbackOutlined, StopOutlined } from '@ant-design/icons';
import {
  Button,
  Card,
  Descriptions,
  Drawer,
  Form,
  Input,
  InputNumber,
  Modal,
  Popconfirm,
  Select,
  Space,
  Switch,
  Table,
  Tag,
  message,
} from 'antd';
import { tradeApi } from '../api/tradeApi';
import type { OrderDetailResponse, PlanWithMappings, TradeOrder } from '../types/trade';
import {
  BILLING_MODE_META,
  CHANNEL_META,
  ORDER_STATUS_META,
  formatDateTime,
  formatYuan,
  getChannelTagStyle,
} from '../utils/format';

export const OrdersPage: React.FC = () => {
  const [orders, setOrders] = useState<TradeOrder[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(false);
  const [filters, setFilters] = useState<{
    orderNo?: string;
    userId?: string;
    channel?: string;
    orderStatus?: string;
    billingMode?: string;
  }>({});

  const [detailOpen, setDetailOpen] = useState(false);
  const [detail, setDetail] = useState<OrderDetailResponse | null>(null);

  const [refundOpen, setRefundOpen] = useState(false);
  const [refundOrder, setRefundOrder] = useState<TradeOrder | null>(null);
  const [refundForm] = Form.useForm();

  const [sandboxOpen, setSandboxOpen] = useState(false);
  const [plans, setPlans] = useState<PlanWithMappings[]>([]);
  const [sandboxForm] = Form.useForm();

  const load = async (targetPage = page) => {
    setLoading(true);
    try {
      const res = await tradeApi.listOrders({ ...filters, page: targetPage, pageSize: 15 });
      setOrders(res.records);
      setTotal(res.total);
      setPage(res.page);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load(1);
  }, [filters]);

  const openDetail = async (orderNo: string) => {
    const res = await tradeApi.getOrderDetail(orderNo);
    setDetail(res);
    setDetailOpen(true);
  };

  const handleCloseOrder = async (orderNo: string) => {
    await tradeApi.closeOrder(orderNo);
    message.success('订单已关闭');
    await load();
  };

  const openRefundModal = (order: TradeOrder) => {
    setRefundOrder(order);
    refundForm.setFieldsValue({
      refundAmountYuan: order.amountCents / 100,
      reason: '客服后台操作退款',
      revokeEntitlement: true,
    });
    setRefundOpen(true);
  };

  const submitRefund = async () => {
    if (!refundOrder) return;
    const values = await refundForm.validateFields();
    await tradeApi.createRefund({
      orderNo: refundOrder.orderNo,
      refundAmountCents: Math.round(Number(values.refundAmountYuan) * 100),
      reason: values.reason,
      operator: 'admin',
      revokeEntitlement: Boolean(values.revokeEntitlement),
    });
    message.success('退款已执行成功');
    setRefundOpen(false);
    await load();
  };

  const openSandboxModal = async () => {
    const planRes = await tradeApi.listPlans({ status: 'ON_SALE', page: 1, pageSize: 50 });
    setPlans(planRes.records);
    sandboxForm.setFieldsValue({
      userId: 'u_demo_001',
      userNickname: '沙箱体验用户',
      planCode: planRes.records[0]?.plan.planCode ?? 'VIP_MONTH_AUTO',
      channel: 'ALIPAY',
      autoPay: true,
    });
    setSandboxOpen(true);
  };

  const submitSandboxOrder = async () => {
    const values = await sandboxForm.validateFields();
    const res = await tradeApi.sandboxCreateOrder(values);
    message.success(
      values.autoPay
        ? `沙箱下单并模拟支付成功：${res.order.orderNo}`
        : `沙箱待支付订单已创建：${res.order.orderNo}`,
    );
    setSandboxOpen(false);
    await load(1);
  };

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <Card className="filter-card">
        <Space wrap style={{ width: '100%', justifyContent: 'space-between' }}>
          <Space wrap>
            <Input.Search
              allowClear
              placeholder="订单号"
              style={{ width: 190 }}
              onSearch={(orderNo) => setFilters((f) => ({ ...f, orderNo }))}
            />
            <Input.Search
              allowClear
              placeholder="用户 ID"
              style={{ width: 140 }}
              onSearch={(userId) => setFilters((f) => ({ ...f, userId }))}
            />
            <Select
              allowClear
              placeholder="支付渠道"
              style={{ width: 140 }}
              options={Object.entries(CHANNEL_META).map(([k, v]) => ({ label: v.label, value: k }))}
              onChange={(channel) => setFilters((f) => ({ ...f, channel }))}
            />
            <Select
              allowClear
              placeholder="订单状态"
              style={{ width: 140 }}
              options={Object.entries(ORDER_STATUS_META).map(([k, v]) => ({ label: v.label, value: k }))}
              onChange={(orderStatus) => setFilters((f) => ({ ...f, orderStatus }))}
            />
          </Space>
          <Button type="primary" icon={<ExperimentOutlined />} onClick={() => void openSandboxModal()}>
            沙箱下单 / 模拟支付
          </Button>
        </Space>
      </Card>

      <Card>
        <Table<TradeOrder>
          rowKey="orderNo"
          loading={loading}
          dataSource={orders}
          pagination={{
            current: page,
            pageSize: 15,
            total,
            onChange: (p) => void load(p),
          }}
          columns={[
            {
              title: '订单号',
              dataIndex: 'orderNo',
              width: 205,
              render: (v: string) => <span className="mono-id">{v}</span>,
            },
            {
              title: '用户',
              render: (_, r) => (
                <div>
                  <div style={{ fontWeight: 500 }}>{r.userNickname || r.userId}</div>
                  <div className="mono-id" style={{ fontSize: 11, color: '#94a3b8' }}>
                    {r.userId}
                  </div>
                </div>
              ),
            },
            {
              title: '商品 / 模式',
              render: (_, r) => {
                const bm = BILLING_MODE_META[r.billingMode] ?? { label: r.billingMode, color: 'default' };
                return (
                  <Space direction="vertical" size={2}>
                    <span style={{ fontWeight: 500 }}>{r.planName}</span>
                    <Tag color={bm.color}>{bm.label}</Tag>
                  </Space>
                );
              },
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
            {
              title: '操作',
              width: 210,
              render: (_, r) => (
                <Space>
                  <Button size="small" icon={<EyeOutlined />} onClick={() => void openDetail(r.orderNo)}>
                    详情
                  </Button>
                  {r.orderStatus === 'PENDING_PAY' && (
                    <Popconfirm title="确认关闭该待支付订单？" onConfirm={() => void handleCloseOrder(r.orderNo)}>
                      <Button size="small" icon={<StopOutlined />}>
                        关单
                      </Button>
                    </Popconfirm>
                  )}
                  {(r.orderStatus === 'PAID' || r.orderStatus === 'PARTIAL_REFUNDED') && (
                    <Button size="small" danger icon={<RollbackOutlined />} onClick={() => openRefundModal(r)}>
                      退款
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
            <span>订单详情</span>
            <span className="mono-id" style={{ color: '#64748b' }}>
              {detail?.order.orderNo ?? ''}
            </span>
          </Space>
        }
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
        width={740}
      >
        {detail && (
          <Space direction="vertical" size={16} style={{ width: '100%' }}>
            <Descriptions bordered size="small" column={2}>
              <Descriptions.Item label="订单号">
                <span className="mono-id">{detail.order.orderNo}</span>
              </Descriptions.Item>
              <Descriptions.Item label="订单状态">
                <Tag color={ORDER_STATUS_META[detail.order.orderStatus]?.color}>
                  {ORDER_STATUS_META[detail.order.orderStatus]?.label ?? detail.order.orderStatus}
                </Tag>
              </Descriptions.Item>
              <Descriptions.Item label="用户 ID">
                <span className="mono-id">{detail.order.userId}</span>
              </Descriptions.Item>
              <Descriptions.Item label="支付渠道">
                <Tag style={getChannelTagStyle(detail.order.channel)}>
                  {CHANNEL_META[detail.order.channel]?.label ?? detail.order.channel}
                </Tag>
              </Descriptions.Item>
              <Descriptions.Item label="会员卡">
                {detail.order.planName} ({detail.order.durationDays} 天)
              </Descriptions.Item>
              <Descriptions.Item label="金额">
                <span className="price-amount">{formatYuan(detail.order.amountCents)}</span>
              </Descriptions.Item>
              <Descriptions.Item label="渠道流水号">
                <span className="mono-id">{detail.order.channelTradeNo || '—'}</span>
              </Descriptions.Item>
              <Descriptions.Item label="幂等键">
                <span className="mono-id">{detail.order.idempotencyKey}</span>
              </Descriptions.Item>
              <Descriptions.Item label="支付时间">{formatDateTime(detail.order.paidAt)}</Descriptions.Item>
              <Descriptions.Item label="创建时间">{formatDateTime(detail.order.createdAt)}</Descriptions.Item>
            </Descriptions>

            {detail.subscription && (
              <Card size="small" title="关联连续包期订阅">
                <Descriptions size="small" column={2}>
                  <Descriptions.Item label="订阅号">
                    <span className="mono-id">{detail.subscription.subscriptionNo}</span>
                  </Descriptions.Item>
                  <Descriptions.Item label="状态">{detail.subscription.status}</Descriptions.Item>
                  <Descriptions.Item label="协议/Token">
                    <span className="mono-id">{detail.subscription.externalAgreementNo}</span>
                  </Descriptions.Item>
                  <Descriptions.Item label="已续费次数">{detail.subscription.renewalCount}</Descriptions.Item>
                </Descriptions>
              </Card>
            )}

            <Card size="small" title="支付/退款流水">
              <Table
                size="small"
                rowKey="txNo"
                pagination={false}
                dataSource={detail.transactions}
                columns={[
                  { title: '流水号', dataIndex: 'txNo', render: (v: string) => <span className="mono-id">{v}</span> },
                  { title: '类型', dataIndex: 'txType' },
                  {
                    title: '金额',
                    dataIndex: 'amountCents',
                    align: 'right',
                    render: (v: number) => <span className="price-amount">{formatYuan(v)}</span>,
                  },
                  { title: '状态', dataIndex: 'txStatus' },
                  { title: '完成时间', dataIndex: 'completedAt', render: (v: string) => formatDateTime(v) },
                ]}
              />
            </Card>
          </Space>
        )}
      </Drawer>

      <Modal
        title={`发起退款：${refundOrder?.orderNo ?? ''}`}
        open={refundOpen}
        onCancel={() => setRefundOpen(false)}
        onOk={() => void submitRefund()}
      >
        <Form form={refundForm} layout="vertical">
          <Form.Item name="refundAmountYuan" label="退款金额（元）" rules={[{ required: true }]}>
            <InputNumber min={0.01} precision={2} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="reason" label="退款原因" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="revokeEntitlement" label="同步回收会员权益天数" valuePropName="checked">
            <Switch />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="沙箱下单与四渠道支付模拟"
        open={sandboxOpen}
        onCancel={() => setSandboxOpen(false)}
        onOk={() => void submitSandboxOrder()}
      >
        <Form form={sandboxForm} layout="vertical">
          <Form.Item name="userId" label="用户 ID" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="userNickname" label="用户昵称">
            <Input />
          </Form.Item>
          <Form.Item name="planCode" label="选择会员卡" rules={[{ required: true }]}>
            <Select
              options={plans.map((p) => ({
                label: `${p.plan.planName} (${formatYuan(p.plan.salePriceCents)})`,
                value: p.plan.planCode,
              }))}
            />
          </Form.Item>
          <Form.Item name="channel" label="支付渠道" rules={[{ required: true }]}>
            <Select options={Object.entries(CHANNEL_META).map(([k, v]) => ({ label: v.label, value: k }))} />
          </Form.Item>
          <Form.Item name="autoPay" label="立即模拟支付成功回调并开通权益" valuePropName="checked">
            <Switch />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
};
