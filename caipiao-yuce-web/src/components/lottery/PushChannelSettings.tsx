'use client';

import React, { useEffect, useState } from 'react';
import { Loader2, Save, Send, Webhook } from 'lucide-react';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import { useToast } from '@/components/common/ToastProvider';
import type { PushChannelConfigItem } from '@/lib/modules/push/models/response/pushConfig.response';

interface PushChannelSettingsProps {
  channels: PushChannelConfigItem[];
  onSaved: () => Promise<void> | void;
}

interface ChannelInput {
  webhook: string;
  secret: string;
}

// 注释：从接口渠道配置中提取表单回显值
// 时间：2026/12/30 23:50
function resolveChannelInput(channels: PushChannelConfigItem[], channelCode: string): ChannelInput {
  const found = channels.find(function match(item) {
    return item.channel === channelCode;
  });
  return {
    webhook: found?.webhook || '',
    secret: found?.secret || '',
  };
}

// 注释：推送渠道 (钉钉 / 飞书) Webhook 配置组件
// 时间：2026/12/30 22:00
export function PushChannelSettings({ channels, onSaved }: PushChannelSettingsProps) {
  const { showToast } = useToast();
  const [dingtalk, setDingtalk] = useState<ChannelInput>(function initDingtalk() {
    return resolveChannelInput(channels, 'DINGTALK');
  });
  const [feishu, setFeishu] = useState<ChannelInput>(function initFeishu() {
    return resolveChannelInput(channels, 'FEISHU');
  });
  const [saving, setSaving] = useState<boolean>(false);
  const [testingChannel, setTestingChannel] = useState<string>('');

  const savedSignature = [
    resolveChannelInput(channels, 'DINGTALK').webhook,
    resolveChannelInput(channels, 'DINGTALK').secret,
    resolveChannelInput(channels, 'FEISHU').webhook,
    resolveChannelInput(channels, 'FEISHU').secret,
  ].join('|');

  // 注释：后端保存结果变化时同步回显到表单 (不覆盖未保存的本地编辑)
  // 时间：2026/12/30 23:50
  useEffect(function syncSavedChannels() {
    setDingtalk(resolveChannelInput(channels, 'DINGTALK'));
    setFeishu(resolveChannelInput(channels, 'FEISHU'));
  }, [savedSignature]);

  // 注释：查找指定渠道配置
  // 时间：2026/12/30 22:00
  function findChannel(channelCode: string): PushChannelConfigItem | undefined {
    return channels.find(function match(item) {
      return item.channel === channelCode;
    });
  }

  // 注释：保存钉钉与飞书渠道配置
  // 时间：2026/12/30 22:00
  async function handleSaveChannels() {
    setSaving(true);
    try {
      const res = await NetWorkController.savePushChannelConfig({
        dingtalk: {
          webhook: dingtalk.webhook.trim(),
          secret: dingtalk.secret.trim(),
        },
        feishu: {
          webhook: feishu.webhook.trim(),
          secret: feishu.secret.trim(),
        },
      });
      if (res?.code === 200) {
        showToast('渠道配置已保存', 'success');
        await onSaved();
      } else {
        showToast(res?.message || '保存渠道配置失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '保存渠道配置失败', 'error');
    } finally {
      setSaving(false);
    }
  }

  // 注释：发送指定渠道测试消息 (直接使用当前输入值，无需先保存)
  // 时间：2026/12/30 22:30
  async function handleTest(channel: 'DINGTALK' | 'FEISHU', input: ChannelInput) {
    setTestingChannel(channel);
    try {
      const res = await NetWorkController.testPush({
        channel,
        webhook: input.webhook.trim() || undefined,
        secret: input.secret.trim() || undefined,
      });
      if (res?.code === 200 && res.data?.success) {
        showToast(res.data.message || '测试消息发送成功', 'success');
      } else {
        showToast(res?.data?.message || res?.message || '测试消息发送失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '测试推送失败', 'error');
    } finally {
      setTestingChannel('');
    }
  }

  // 注释：渲染单个渠道配置输入框
  // 时间：2026/12/30 22:00
  function renderChannelInputs(
    channelKey: 'dingtalk' | 'feishu',
    placeholder: string,
    input: ChannelInput
  ) {
    const info = findChannel(channelKey === 'dingtalk' ? 'DINGTALK' : 'FEISHU');
    return (
      <div className="space-y-2.5">
        <div>
          <label className="block text-[11px] text-gray-500 mb-1">
            Webhook 地址{info?.webhookConfigured ? '（已保存，可修改后重新保存）' : ''}
          </label>
          <input
            type="text"
            name={`push_${channelKey}_webhook`}
            autoComplete="off"
            value={input.webhook}
            onChange={function handleWebhookChange(e) {
              if (channelKey === 'dingtalk') {
                setDingtalk({ ...input, webhook: e.target.value });
              } else {
                setFeishu({ ...input, webhook: e.target.value });
              }
            }}
            placeholder={placeholder}
            className="w-full bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-xs text-white placeholder-gray-600 focus:outline-none"
          />
        </div>
        <div>
          <label className="block text-[11px] text-gray-500 mb-1">
            加签密钥（可选{info?.secretConfigured ? '，已保存，可修改后重新保存' : ''}）
          </label>
          <input
            type="password"
            name={`push_${channelKey}_secret`}
            autoComplete="new-password"
            value={input.secret}
            onChange={function handleSecretChange(e) {
              if (channelKey === 'dingtalk') {
                setDingtalk({ ...input, secret: e.target.value });
              } else {
                setFeishu({ ...input, secret: e.target.value });
              }
            }}
            placeholder="机器人安全设置中的加签密钥，未启用加签可留空"
            className="w-full bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-xs text-white placeholder-gray-600 focus:outline-none"
          />
        </div>
      </div>
    );
  }

  // 注释：渲染单个渠道配置卡片
  // 时间：2026/12/30 22:00
  function renderChannelCard(
    channelKey: 'dingtalk' | 'feishu',
    title: string,
    placeholder: string,
    input: ChannelInput
  ) {
    const channelCode = channelKey === 'dingtalk' ? 'DINGTALK' : 'FEISHU';
    const info = findChannel(channelCode);
    const canTest = input.webhook.trim() !== '';
    return (
      <div className="rounded-xl bg-[#10141c] border border-[#242b39] p-3.5 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="text-xs font-semibold text-gray-200 flex items-center gap-1.5">
            <Webhook className="w-3.5 h-3.5 text-gray-400" />
            {title}
            {info?.webhookConfigured && (
              <span className="px-2 py-0.5 rounded-md bg-emerald-500/10 border border-emerald-500/30 text-emerald-300 text-[10px]">
                已配置
              </span>
            )}
          </span>
          <button
            type="button"
            disabled={testingChannel !== '' || !canTest}
            onClick={function handleTestClick() {
              handleTest(channelCode, input);
            }}
            className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-[11px] bg-[#0f131b] border border-[#2a3140] text-gray-300 hover:border-sky-500/60 hover:text-sky-300 disabled:opacity-40 active:scale-[0.98]"
          >
            {testingChannel === channelCode ? <Loader2 className="w-3 h-3 animate-spin" /> : <Send className="w-3 h-3" />}
            测试推送
          </button>
        </div>
        {renderChannelInputs(channelKey, placeholder, input)}
      </div>
    );
  }

  // 注释：渲染渠道配置完整区域
  // 时间：2026/12/30 22:00
  function renderChannels() {
    return (
      <div className="space-y-3">
        <div className="flex items-center justify-between gap-2">
          <h4 className="text-xs font-semibold text-gray-200">推送渠道配置</h4>
          <button
            type="button"
            onClick={handleSaveChannels}
            disabled={saving}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-[11px] font-medium bg-[#0f131b] border border-[#2a3140] text-gray-200 hover:border-emerald-500/60 hover:text-emerald-300 disabled:opacity-50 active:scale-[0.98]"
          >
            {saving ? <Loader2 className="w-3 h-3 animate-spin" /> : <Save className="w-3 h-3" />}
            保存渠道配置
          </button>
        </div>
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-3">
          {renderChannelCard('dingtalk', '钉钉机器人', 'https://oapi.dingtalk.com/robot/send?access_token=xxx', dingtalk)}
          {renderChannelCard('feishu', '飞书机器人', 'https://open.feishu.cn/open-apis/bot/v2/hook/xxx', feishu)}
        </div>
        <p className="text-[11px] text-gray-500">
          钉钉与飞书可同时保存；测试推送会直接使用当前输入框中的 Webhook 与密钥，无需先保存。
        </p>
      </div>
    );
  }

  return <div>{renderChannels()}</div>;
}
