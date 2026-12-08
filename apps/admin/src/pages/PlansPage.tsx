import React, { useEffect, useState } from 'react';
import { EditOutlined, PlusOutlined, SettingOutlined } from '@ant-design/icons';
import {
  Button,
  Card,
  Drawer,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Space,
  Switch,
  Table,
  Tag,
  message,
} from 'antd';
import { tradeApi } from '../api/tradeApi';
import type { MembershipPlan, PaymentChannel, PlanChannelMapping, PlanWithMappings } from '../types/trade';
import {
  BILLING_MODE_META,
  CHANNEL_META,
  PERIOD_TYPE_LABEL,
  PLAN_STATUS_META,
  formatYuan,
  getChannelTagStyle,
} from '../utils/format';

const ALL_CHANNELS: PaymentChannel[] = ['ALIPAY', 'WECHAT_PAY', 'APPLE_IAP', 'GOOGLE_PLAY'];

export const PlansPage: React.FC = () => {
  const [rows, setRows] = useState<PlanWithMappings[]>([]);
  const [loading, setLoading] = useState(false);
  const [filters, setFilters] = useState<{ billingMode?: string; periodType?: string; status?: string; keyword?: string }>({});

  const [planModalOpen, setPlanModalOpen] = useState(false);
  const [editingPlan, setEditingPlan] = useState<MembershipPlan | null>(null);
  const [planForm] = Form.useForm();
  const billingModeWatch = Form.useWatch('billingMode', planForm);

  const [mappingDrawerOpen, setMappingDrawerOpen] = useState(false);
  const [mappingPlan, setMappingPlan] = useState<MembershipPlan | null>(null);
  const [mappings, setMappings] = useState<PlanChannelMapping[]>([]);
  const [savingMappings, setSavingMappings] = useState(false);

  const load = async () => {
    setLoading(true);
    try {
      const res = await tradeApi.listPlans({ ...filters, page: 1, pageSize: 50 });
      setRows(res.records);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, [filters]);

  const openCreateModal = () => {
    setEditingPlan(null);
    planForm.setFieldsValue({
      billingMode: 'ONE_TIME',
      periodType: 'MONTHLY',
      durationDays: 30,
      listPriceYuan: 30,
      salePriceYuan: 25,
      renewPriceYuan: 19,
      sortOrder: 100,
    });
    setPlanModalOpen(true);
  };

  const openEditModal = (plan: MembershipPlan) => {
    setEditingPlan(plan);
    planForm.setFieldsValue({
      planCode: plan.planCode,
      planName: plan.planName,
      description: plan.description,
      billingMode: plan.billingMode,
      periodType: plan.periodType,
      durationDays: plan.durationDays,
      listPriceYuan: plan.listPriceCents / 100,
      salePriceYuan: plan.salePriceCents / 100,
      renewPriceYuan: plan.renewPriceCents ? plan.renewPriceCents / 100 : undefined,
      sortOrder: plan.sortOrder,
    });
    setPlanModalOpen(true);
  };

  const handleSavePlan = async () => {
    const values = await planForm.validateFields();
    const payload = {
      planCode: values.planCode,
      planName: values.planName,
      description: values.description,
      billingMode: values.billingMode,
      periodType: values.periodType,
      durationDays: values.durationDays,
      listPriceCents: Math.round(Number(values.listPriceYuan) * 100),
      salePriceCents: Math.round(Number(values.salePriceYuan) * 100),
      renewPriceCents:
        values.billingMode === 'AUTO_RENEW' && values.renewPriceYuan
          ? Math.round(Number(values.renewPriceYuan) * 100)
          : null,
      currency: 'CNY',
      sortOrder: values.sortOrder ?? 100,
    };
    if (editingPlan) {
      await tradeApi.updatePlan(editingPlan.id, payload);
      message.success('会员卡商品已更新');
    } else {
      await tradeApi.createPlan(payload);
      message.success('会员卡商品已创建');
    }
    setPlanModalOpen(false);
    await load();
  };

  const toggleStatus = async (plan: MembershipPlan, checked: boolean) => {
    await tradeApi.updatePlanStatus(plan.id, checked ? 'ON_SALE' : 'OFF_SALE');
    message.success(checked ? '已上架' : '已下架');
    await load();
  };

  const openMappingDrawer = (item: PlanWithMappings) => {
    setMappingPlan(item.plan);
    const byChannel = new Map(item.channelMappings.map((m) => [m.channel, m]));
    const normalized: PlanChannelMapping[] = ALL_CHANNELS.map((ch) => {
      const existing = byChannel.get(ch);
      return (
        existing ?? {
          channel: ch,
          externalProductId: item.plan.planCode.toLowerCase(),
          externalBasePlanId: null,
          externalOfferId: null,
          channelPriceCents: item.plan.salePriceCents,
          currency: item.plan.currency,
          enabled: 1,
        }
      );
    });
    setMappings(normalized);
    setMappingDrawerOpen(true);
  };

  const updateMappingField = <K extends keyof PlanChannelMapping>(
    channel: PaymentChannel,
    field: K,
    value: PlanChannelMapping[K],
  ) => {
    setMappings((prev) => prev.map((m) => (m.channel === channel ? { ...m, [field]: value } : m)));
  };

  const saveMappings = async () => {
    if (!mappingPlan) return;
    setSavingMappings(true);
    try {
      await tradeApi.savePlanMappings(mappingPlan.id, mappings);
      message.success('四渠道 SKU 映射已保存');
      setMappingDrawerOpen(false);
      await load();
    } finally {
      setSavingMappings(false);
    }
  };

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <Card className="filter-card">
        <Space wrap style={{ width: '100%', justifyContent: 'space-between' }}>
          <Space wrap>
            <Input.Search
              allowClear
              placeholder="搜索商品编码或名称"
              style={{ width: 220 }}
              onSearch={(keyword) => setFilters((f) => ({ ...f, keyword }))}
            />
            <Select
              allowClear
              placeholder="计费模式"
              style={{ width: 140 }}
              options={[
                { label: '普通单次卡', value: 'ONE_TIME' },
                { label: '连续包期卡', value: 'AUTO_RENEW' },
              ]}
              onChange={(billingMode) => setFilters((f) => ({ ...f, billingMode }))}
            />
            <Select
              allowClear
              placeholder="周期类型"
              style={{ width: 120 }}
              options={[
                { label: '月卡', value: 'MONTHLY' },
                { label: '季卡', value: 'QUARTERLY' },
                { label: '年卡', value: 'YEARLY' },
              ]}
              onChange={(periodType) => setFilters((f) => ({ ...f, periodType }))}
            />
            <Select
              allowClear
              placeholder="状态"
              style={{ width: 120 }}
              options={[
                { label: '在售', value: 'ON_SALE' },
                { label: '已下架', value: 'OFF_SALE' },
                { label: '草稿', value: 'DRAFT' },
              ]}
              onChange={(status) => setFilters((f) => ({ ...f, status }))}
            />
          </Space>
          <Button type="primary" icon={<PlusOutlined />} onClick={openCreateModal}>
            新建会员卡商品
          </Button>
        </Space>
      </Card>

      <Card>
        <Table<PlanWithMappings>
          rowKey={(r) => r.plan.id}
          loading={loading}
          dataSource={rows}
          pagination={false}
          columns={[
            {
              title: '商品编码 / 名称',
              render: (_, r) => (
                <div>
                  <div style={{ fontWeight: 600, color: '#0f172a' }}>{r.plan.planName}</div>
                  <div className="mono-id" style={{ fontSize: 12, color: '#64748b' }}>
                    {r.plan.planCode}
                  </div>
                </div>
              ),
            },
            {
              title: '计费模式',
              render: (_, r) => {
                const m = BILLING_MODE_META[r.plan.billingMode] ?? { label: r.plan.billingMode, color: 'default' };
                return <Tag color={m.color}>{m.label}</Tag>;
              },
            },
            {
              title: '周期 / 天数',
              render: (_, r) => (
                <span className="num-tabular">
                  {PERIOD_TYPE_LABEL[r.plan.periodType] ?? r.plan.periodType} · {r.plan.durationDays} 天
                </span>
              ),
            },
            {
              title: '价格策略',
              render: (_, r) => (
                <Space direction="vertical" size={2}>
                  <Space size={8}>
                    <span className="price-amount" style={{ fontSize: 15 }}>
                      {formatYuan(r.plan.salePriceCents)}
                    </span>
                    <span style={{ color: '#94a3b8', textDecoration: 'line-through', fontSize: 12 }} className="num-tabular">
                      {formatYuan(r.plan.listPriceCents)}
                    </span>
                  </Space>
                  {r.plan.billingMode === 'AUTO_RENEW' && (
                    <Tag color="warning" style={{ marginInlineEnd: 0, width: 'fit-content' }}>
                      次期续费 {formatYuan(r.plan.renewPriceCents)}
                    </Tag>
                  )}
                </Space>
              ),
            },
            {
              title: '已开通渠道映射',
              render: (_, r) => (
                <Space wrap size={4}>
                  {r.channelMappings
                    .filter((m) => m.enabled === 1)
                    .map((m) => {
                      const cm = CHANNEL_META[m.channel] ?? { label: m.channel, color: 'default' };
                      return (
                        <Tag key={m.channel} style={getChannelTagStyle(m.channel)}>
                          {cm.label}
                        </Tag>
                      );
                    })}
                </Space>
              ),
            },
            {
              title: '上架状态',
              render: (_, r) => {
                const sm = PLAN_STATUS_META[r.plan.status] ?? { label: r.plan.status, color: 'default' };
                return (
                  <Space>
                    <Switch checked={r.plan.status === 'ON_SALE'} onChange={(c) => void toggleStatus(r.plan, c)} />
                    <Tag color={sm.color}>{sm.label}</Tag>
                  </Space>
                );
              },
            },
            {
              title: '操作',
              width: 195,
              render: (_, r) => (
                <Space>
                  <Button size="small" icon={<EditOutlined />} onClick={() => openEditModal(r.plan)}>
                    编辑
                  </Button>
                  <Button size="small" icon={<SettingOutlined />} onClick={() => openMappingDrawer(r)}>
                    渠道映射
                  </Button>
                </Space>
              ),
            },
          ]}
        />
      </Card>

      <Modal
        title={editingPlan ? `编辑会员卡：${editingPlan.planName}` : '新建会员卡商品'}
        open={planModalOpen}
        onCancel={() => setPlanModalOpen(false)}
        onOk={() => void handleSavePlan()}
        width={580}
      >
        <Form form={planForm} layout="vertical">
          <Form.Item name="planCode" label="商品编码" rules={[{ required: true, message: '请输入商品编码' }]}>
            <Input disabled={Boolean(editingPlan)} placeholder="例如 VIP_MONTH_ONCE" />
          </Form.Item>
          <Form.Item name="planName" label="商品名称" rules={[{ required: true, message: '请输入商品名称' }]}>
            <Input placeholder="例如 普通月卡" />
          </Form.Item>
          <Form.Item name="description" label="商品描述">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Space style={{ width: '100%' }} size={12}>
            <Form.Item name="billingMode" label="计费模式" rules={[{ required: true }]} style={{ flex: 1 }}>
              <Select
                options={[
                  { label: '普通单次卡 (ONE_TIME)', value: 'ONE_TIME' },
                  { label: '连续包期卡 (AUTO_RENEW)', value: 'AUTO_RENEW' },
                ]}
              />
            </Form.Item>
            <Form.Item name="periodType" label="周期类型" rules={[{ required: true }]} style={{ flex: 1 }}>
              <Select
                options={[
                  { label: '月卡 (MONTHLY)', value: 'MONTHLY' },
                  { label: '季卡 (QUARTERLY)', value: 'QUARTERLY' },
                  { label: '年卡 (YEARLY)', value: 'YEARLY' },
                ]}
              />
            </Form.Item>
            <Form.Item name="durationDays" label="有效天数" rules={[{ required: true }]} style={{ width: 120 }}>
              <InputNumber min={1} style={{ width: '100%' }} />
            </Form.Item>
          </Space>
          <Space style={{ width: '100%' }} size={12}>
            <Form.Item name="listPriceYuan" label="原价（元）" rules={[{ required: true }]}>
              <InputNumber min={0.01} precision={2} />
            </Form.Item>
            <Form.Item name="salePriceYuan" label="售价/首期价（元）" rules={[{ required: true }]}>
              <InputNumber min={0.01} precision={2} />
            </Form.Item>
            {billingModeWatch === 'AUTO_RENEW' && (
              <Form.Item
                name="renewPriceYuan"
                label="续费价（元）"
                rules={[{ required: true, message: '连续包期必须填写续费价' }]}
              >
                <InputNumber min={0.01} precision={2} />
              </Form.Item>
            )}
          </Space>
          <Form.Item name="sortOrder" label="排序值">
            <InputNumber min={0} />
          </Form.Item>
        </Form>
      </Modal>

      <Drawer
        title={`四渠道 SKU 映射：${mappingPlan?.planName ?? ''}`}
        open={mappingDrawerOpen}
        onClose={() => setMappingDrawerOpen(false)}
        width={660}
        extra={
          <Button type="primary" loading={savingMappings} onClick={() => void saveMappings()}>
            保存全部映射
          </Button>
        }
      >
        <Space direction="vertical" size={16} style={{ width: '100%' }}>
          {mappings.map((m) => {
            const cm = CHANNEL_META[m.channel] ?? { label: m.channel, hex: '#4f46e5' };
            return (
              <Card
                key={m.channel}
                size="small"
                style={{ borderLeft: `3px solid ${cm.hex}` }}
                title={<Tag style={getChannelTagStyle(m.channel)}>{cm.label}</Tag>}
                extra={
                  <Switch
                    checked={m.enabled === 1}
                    checkedChildren="启用"
                    unCheckedChildren="停用"
                    onChange={(checked) => updateMappingField(m.channel, 'enabled', checked ? 1 : 0)}
                  />
                }
              >
                <Space direction="vertical" size={10} style={{ width: '100%' }}>
                  <div>
                    <div style={{ fontSize: 12, color: '#64748b', marginBottom: 4 }}>
                      渠道商品 ID（Apple Product ID / Google Product ID / 直连编码）
                    </div>
                    <Input
                      value={m.externalProductId}
                      onChange={(e) => updateMappingField(m.channel, 'externalProductId', e.target.value)}
                    />
                  </div>
                  <Space style={{ width: '100%' }} size={12}>
                    <div style={{ flex: 1 }}>
                      <div style={{ fontSize: 12, color: '#64748b', marginBottom: 4 }}>
                        BasePlan / 协议模板 ID（可选）
                      </div>
                      <Input
                        value={m.externalBasePlanId ?? ''}
                        onChange={(e) => updateMappingField(m.channel, 'externalBasePlanId', e.target.value)}
                      />
                    </div>
                    <div style={{ flex: 1 }}>
                      <div style={{ fontSize: 12, color: '#64748b', marginBottom: 4 }}>Offer ID（可选）</div>
                      <Input
                        value={m.externalOfferId ?? ''}
                        onChange={(e) => updateMappingField(m.channel, 'externalOfferId', e.target.value)}
                      />
                    </div>
                    <div style={{ width: 140 }}>
                      <div style={{ fontSize: 12, color: '#64748b', marginBottom: 4 }}>渠道价格（元）</div>
                      <InputNumber
                        min={0.01}
                        precision={2}
                        style={{ width: '100%' }}
                        value={m.channelPriceCents / 100}
                        onChange={(val) =>
                          updateMappingField(m.channel, 'channelPriceCents', Math.round(Number(val ?? 0) * 100))
                        }
                      />
                    </div>
                  </Space>
                </Space>
              </Card>
            );
          })}
        </Space>
      </Drawer>
    </Space>
  );
};
