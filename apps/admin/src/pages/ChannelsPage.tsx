import React, { useEffect, useState } from 'react';
import { EditOutlined } from '@ant-design/icons';
import { Alert, Button, Card, Col, Descriptions, Form, Input, Modal, Row, Space, Switch, Tag, message } from 'antd';
import { tradeApi } from '../api/tradeApi';
import type { ChannelConfig } from '../types/trade';
import { CHANNEL_META, formatDateTime, getChannelTagStyle } from '../utils/format';

export const ChannelsPage: React.FC = () => {
  const [channels, setChannels] = useState<ChannelConfig[]>([]);
  const [loading, setLoading] = useState(false);
  const [editing, setEditing] = useState<ChannelConfig | null>(null);
  const [form] = Form.useForm();

  const load = async () => {
    setLoading(true);
    try {
      const res = await tradeApi.listChannels();
      setChannels(res);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const openEdit = (cfg: ChannelConfig) => {
    setEditing(cfg);
    form.setFieldsValue({
      displayName: cfg.displayName,
      enabled: cfg.enabled === 1,
      sandboxMode: cfg.sandboxMode === 1,
      supportsAutoRenew: cfg.supportsAutoRenew === 1,
      appId: cfg.appId,
      merchantOrBundleId: cfg.merchantOrBundleId,
      notifyUrl: cfg.notifyUrl,
      extraConfigJson: cfg.extraConfigJson ?? '',
    });
  };

  const handleSave = async () => {
    if (!editing) return;
    const values = await form.validateFields();
    await tradeApi.updateChannel(editing.channel, {
      displayName: values.displayName,
      enabled: values.enabled ? 1 : 0,
      sandboxMode: values.sandboxMode ? 1 : 0,
      supportsAutoRenew: values.supportsAutoRenew ? 1 : 0,
      appId: values.appId,
      merchantOrBundleId: values.merchantOrBundleId,
      notifyUrl: values.notifyUrl,
      extraConfigJson: values.extraConfigJson,
      updatedBy: 'admin',
    });
    message.success(`${editing.displayName} 配置已保存`);
    setEditing(null);
    await load();
  };

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <Alert
        type="info"
        showIcon
        style={{ borderRadius: 12 }}
        message="安全提示：支付网关私钥、APIv3 密钥、Apple Shared Secret 及 Google Service Account 凭证均通过服务端环境变量注入，后台仅管理非敏感路由与沙箱开关。"
      />

      <Row gutter={[16, 16]}>
        {channels.map((cfg) => {
          const meta = CHANNEL_META[cfg.channel] ?? { label: cfg.channel, hex: '#4f46e5' };
          return (
            <Col xs={24} lg={12} key={cfg.channel}>
              <Card
                loading={loading}
                style={{ borderTop: `3px solid ${meta.hex}` }}
                title={
                  <Space>
                    <Tag style={getChannelTagStyle(cfg.channel)}>{meta.label}</Tag>
                    <span>{cfg.displayName}</span>
                  </Space>
                }
                extra={
                  <Space>
                    <Tag color={cfg.sandboxMode === 1 ? 'processing' : 'warning'}>
                      {cfg.sandboxMode === 1 ? '沙箱模式' : '生产模式'}
                    </Tag>
                    <Tag color={cfg.enabled === 1 ? 'success' : 'default'}>
                      {cfg.enabled === 1 ? '已启用' : '已停用'}
                    </Tag>
                    <Button size="small" icon={<EditOutlined />} onClick={() => openEdit(cfg)}>
                      配置
                    </Button>
                  </Space>
                }
              >
                <Descriptions size="small" column={1} bordered>
                  <Descriptions.Item label="AppID / Package / Bundle">
                    <span className="mono-id">{cfg.appId}</span>
                  </Descriptions.Item>
                  <Descriptions.Item label="商户号 / Store ID">
                    <span className="mono-id">{cfg.merchantOrBundleId}</span>
                  </Descriptions.Item>
                  <Descriptions.Item label="回调通知地址">
                    <span className="mono-id">{cfg.notifyUrl}</span>
                  </Descriptions.Item>
                  <Descriptions.Item label="连续包期能力">
                    {cfg.supportsAutoRenew === 1 ? '支持自动续费 / 代扣' : '仅单次支付'}
                  </Descriptions.Item>
                  <Descriptions.Item label="最后更新">
                    <span className="num-tabular">{formatDateTime(cfg.updatedAt)}</span>
                  </Descriptions.Item>
                </Descriptions>
              </Card>
            </Col>
          );
        })}
      </Row>

      <Modal
        title={`编辑支付渠道：${editing?.displayName ?? ''}`}
        open={Boolean(editing)}
        onCancel={() => setEditing(null)}
        onOk={() => void handleSave()}
        width={580}
      >
        <Form form={form} layout="vertical">
          <Form.Item name="displayName" label="渠道显示名称" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Space size={24}>
            <Form.Item name="enabled" label="启用渠道" valuePropName="checked">
              <Switch />
            </Form.Item>
            <Form.Item name="sandboxMode" label="沙箱模拟模式" valuePropName="checked">
              <Switch />
            </Form.Item>
            <Form.Item name="supportsAutoRenew" label="支持连续包期" valuePropName="checked">
              <Switch />
            </Form.Item>
          </Space>
          <Form.Item name="appId" label="AppID / Bundle ID / Package Name" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="merchantOrBundleId" label="商户号 / Store ID / PubSub Topic" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="notifyUrl" label="Webhook 回调路由" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="extraConfigJson" label="扩展 JSON 参数">
            <Input.TextArea rows={3} />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
};
