'use client';

import React, { useEffect, useState } from 'react';
import { BellRing, ChevronDown, Loader2, Save, Send, Webhook } from 'lucide-react';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import { useToast } from '@/components/common/ToastProvider';
import { Switch } from '@/components/common/Switch';
import type { LotteryTypeMeta } from '@/lib/modules/lottery/models/response/lotteryType.response';
import type { PushConfigResponse, PushChannelConfigItem } from '@/lib/modules/push/models/response/pushConfig.response';

interface PushSettingsPanelProps {
  types: LotteryTypeMeta[];
}

interface ChannelFormState {
  enabled: boolean;
  webhook: string;
  secret: string;
  webhookConfigured: boolean;
  webhookMasked: string;
  secretConfigured: boolean;
}

const EMPTY_CHANNEL_FORM: ChannelFormState = {
  enabled: false,
  webhook: '',
  secret: '',
  webhookConfigured: false,
  webhookMasked: '',
  secretConfigured: false,
};

const CANDIDATE_OPTIONS = [3, 5, 8, 10];

// 注释：定时预测推送配置面板 (钉钉 / 飞书)
// 时间：2026/12/30 21:00
export function PushSettingsPanel({ types }: PushSettingsPanelProps) {
  const { showToast } = useToast();
  const [expanded, setExpanded] = useState<boolean>(false);
  const [loading, setLoading] = useState<boolean>(true);
  const [saving, setSaving] = useState<boolean>(false);
  const [testingChannel, setTestingChannel] = useState<string>('');
  const [executing, setExecuting] = useState<boolean>(false);
  const [enabled, setEnabled] = useState<boolean>(false);
  const [pushTime, setPushTime] = useState<string>('09:00');
  const [selectedTypes, setSelectedTypes] = useState<string[]>(['SSQ', 'DLT']);
  const [includeLlm, setIncludeLlm] = useState<boolean>(true);
  const [candidateCount, setCandidateCount] = useState<number>(5);
  const [dingtalk, setDingtalk] = useState<ChannelFormState>(EMPTY_CHANNEL_FORM);
  const [feishu, setFeishu] = useState<ChannelFormState>(EMPTY_CHANNEL_FORM);
  const [lastPushTime, setLastPushTime] = useState<string>('');
  const [lastPushResult, setLastPushResult] = useState<string>('');

  // 注释：将渠道配置项转换为表单状态
  // 时间：2026/12/30 21:00
  function toChannelForm(item?: PushChannelConfigItem): ChannelFormState {
    if (!item) {
      return EMPTY_CHANNEL_FORM;
    }
    return {
      enabled: Boolean(item.enabled),
      webhook: '',
      secret: '',
      webhookConfigured: Boolean(item.webhookConfigured),
      webhookMasked: item.webhookMasked || '',
      secretConfigured: Boolean(item.secretConfigured),
    };
  }

  // 注释：加载定时推送配置
  // 时间：2026/12/30 21:00
  async function loadConfig() {
    setLoading(true);
    try {
      const res = await NetWorkController.getPushConfig();
      if (res?.code === 200 && res.data) {
        applyConfig(res.data);
      } else {
        showToast(res?.message || '加载推送配置失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '加载推送配置失败', 'error');
    } finally {
      setLoading(false);
    }
  }

  // 注释：将接口配置回填到表单
  // 时间：2026/12/30 21:00
  function applyConfig(data: PushConfigResponse) {
    setEnabled(Boolean(data.enabled));
    setPushTime(data.pushTime || '09:00');
    setSelectedTypes(data.lotteryTypes && data.lotteryTypes.length > 0 ? data.lotteryTypes : ['SSQ', 'DLT']);
    setIncludeLlm(data.includeLlm !== false);
    setCandidateCount(data.candidateCount || 5);
    setDingtalk(toChannelForm((data.channels || []).find(function matchDingTalk(ch) {
      return ch.channel === 'DINGTALK';
    })));
    setFeishu(toChannelForm((data.channels || []).find(function matchFeishu(ch) {
      return ch.channel === 'FEISHU';
    })));
    setLastPushTime(data.lastPushTime || '');
    setLastPushResult(data.lastPushResult || '');
  }

  useEffect(function initPanel() {
    loadConfig();
  }, []);

  // 注释：切换参与推送的彩种
  // 时间：2026/12/30 21:00
  function handleToggleType(code: string) {
    setSelectedTypes(function update(prev) {
      if (prev.includes(code)) {
        return prev.filter(function remove(item) {
          return item !== code;
        });
      }
      return [...prev, code];
    });
  }

  // 注释：更新单个渠道表单字段
  // 时间：2026/12/30 21:00
  function handleChannelChange(channel: 'dingtalk' | 'feishu', patch: Partial<ChannelFormState>) {
    if (channel === 'dingtalk') {
      setDingtalk(function update(prev) {
        return { ...prev, ...patch };
      });
    } else {
      setFeishu(function update(prev) {
        return { ...prev, ...patch };
      });
    }
  }

  // 注释：保存定时预测推送配置
  // 时间：2026/12/30 21:00
  async function handleSave() {
    if (!pushTime) {
      showToast('请选择每日推送时间', 'error');
      return;
    }
    if (selectedTypes.length === 0) {
      showToast('请至少选择一个预测彩种', 'error');
      return;
    }
    if (enabled && !dingtalk.enabled && !feishu.enabled) {
      showToast('开启定时推送前，请至少启用一个推送渠道', 'error');
      return;
    }
    setSaving(true);
    try {
      const res = await NetWorkController.savePushConfig({
        enabled,
        pushTime,
        lotteryTypes: selectedTypes,
        includeLlm,
        candidateCount,
        dingtalk: {
          enabled: dingtalk.enabled,
          webhook: dingtalk.webhook.trim() || undefined,
          secret: dingtalk.secret.trim() || undefined,
        },
        feishu: {
          enabled: feishu.enabled,
          webhook: feishu.webhook.trim() || undefined,
          secret: feishu.secret.trim() || undefined,
        },
      });
      if (res?.code === 200) {
        showToast('推送配置已保存并生效', 'success');
        await loadConfig();
      } else {
        showToast(res?.message || '保存推送配置失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '保存推送配置失败', 'error');
    } finally {
      setSaving(false);
    }
  }

  // 注释：发送指定渠道的测试消息
  // 时间：2026/12/30 21:00
  async function handleTest(channel: 'DINGTALK' | 'FEISHU') {
    setTestingChannel(channel);
    try {
      const res = await NetWorkController.testPush({ channel });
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

  // 注释：立即执行一次预测并推送
  // 时间：2026/12/30 21:00
  async function handleExecuteNow() {
    setExecuting(true);
    try {
      const res = await NetWorkController.executePush({ lotteryTypes: selectedTypes });
      if (res?.code === 200 && res.data) {
        const message = res.data.message || (res.data.success ? '执行成功' : '执行失败');
        showToast(message, res.data.success ? 'success' : 'error');
        setLastPushTime(res.data.executedAt || '');
        setLastPushResult(message);
      } else {
        showToast(res?.message || '执行预测推送失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '执行预测推送失败', 'error');
    } finally {
      setExecuting(false);
    }
  }

  // 注释：计算折叠态摘要文案
  // 时间：2026/12/30 21:00
  function getSummaryText(): string {
    if (!enabled) {
      return '未开启';
    }
    const channels: string[] = [];
    if (dingtalk.enabled) {
      channels.push('钉钉');
    }
    if (feishu.enabled) {
      channels.push('飞书');
    }
    return `每天 ${pushTime} · ${channels.length > 0 ? channels.join('、') : '未选择渠道'}`;
  }

  // 注释：渲染面板头部
  // 时间：2026/12/30 21:00
  function renderHeader() {
    return (
      <button
        type="button"
        onClick={function handleToggleExpand() {
          setExpanded(!expanded);
        }}
        aria-expanded={expanded}
        className="w-full px-4 py-3 flex flex-wrap items-center justify-between gap-2 text-left"
      >
        <span className="flex items-center gap-2 text-sm font-semibold text-white">
          <BellRing className="w-4 h-4 text-amber-400" />
          定时预测推送（钉钉 / 飞书）
        </span>
        <span className="flex items-center gap-2 text-xs text-gray-400">
          {getSummaryText()}
          <ChevronDown className={`w-4 h-4 transition-transform ${expanded ? 'rotate-180' : ''}`} />
        </span>
      </button>
    );
  }

  // 注释：渲染基础推送配置区域
  // 时间：2026/12/30 21:00
  function renderBasicConfig() {
    return (
      <div className="space-y-3">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div>
            <label className="block text-[11px] text-gray-500 mb-1">每日推送时间 (Asia/Shanghai)</label>
            <input
              type="time"
              value={pushTime}
              onChange={function handleTimeChange(e) {
                setPushTime(e.target.value);
              }}
              className="w-full bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-sm text-white focus:outline-none"
            />
          </div>
          <div>
            <label className="block text-[11px] text-gray-500 mb-1">本地候选注数</label>
            <select
              value={candidateCount}
              onChange={function handleCountChange(e) {
                setCandidateCount(Number(e.target.value));
              }}
              className="w-full bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-sm text-white focus:outline-none"
            >
              {CANDIDATE_OPTIONS.map(function renderOption(count) {
                return <option key={count} value={count}>{count} 注</option>;
              })}
            </select>
          </div>
        </div>
        <div>
          <label className="block text-[11px] text-gray-500 mb-1.5">参与每日预测的彩种</label>
          <div className="flex flex-wrap gap-2">
            {types.map(function renderTypeChip(item) {
              const active = selectedTypes.includes(item.code);
              return (
                <button
                  key={item.code}
                  type="button"
                  onClick={function handleClick() {
                    handleToggleType(item.code);
                  }}
                  className={`px-3 py-1.5 rounded-lg text-xs font-medium border transition-all active:scale-[0.98] ${
                    active ? 'bg-rose-600/20 border-rose-500 text-rose-200' : 'bg-[#0f131b] border-[#2a3140] text-gray-400 hover:text-white'
                  }`}
                >
                  {item.displayName}
                </button>
              );
            })}
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-6">
          <div className="flex items-center gap-2">
            <Switch
              checked={enabled}
              ariaLabel="启用定时预测推送"
              onChange={function handleToggleEnabled(checked) {
                setEnabled(checked);
              }}
            />
            <span className={`text-xs font-medium ${enabled ? 'text-emerald-300' : 'text-gray-400'}`}>
              定时推送 {enabled ? '已开启' : '已关闭'}
            </span>
          </div>
          <div className="flex items-center gap-2">
            <Switch
              checked={includeLlm}
              ariaLabel="定时预测启用大模型融合"
              onChange={function handleToggleLlm(checked) {
                setIncludeLlm(checked);
              }}
            />
            <span className={`text-xs font-medium ${includeLlm ? 'text-amber-300' : 'text-gray-400'}`}>
              大模型融合 {includeLlm ? '已开启' : '已关闭'}
            </span>
          </div>
        </div>
      </div>
    );
  }

  // 注释：渲染单个推送渠道配置卡片
  // 时间：2026/12/30 21:00
  function renderChannelCard(channelKey: 'dingtalk' | 'feishu', title: string, form: ChannelFormState) {
    const channelCode = channelKey === 'dingtalk' ? 'DINGTALK' : 'FEISHU';
    return (
      <div className="rounded-xl bg-[#10141c] border border-[#242b39] p-3.5 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Switch
              checked={form.enabled}
              ariaLabel={`启用${title}推送`}
              onChange={function handleToggle(checked) {
                handleChannelChange(channelKey, { enabled: checked });
              }}
            />
            <span className="text-xs font-semibold text-gray-200 flex items-center gap-1.5">
              <Webhook className="w-3.5 h-3.5 text-gray-400" />
              {title}
            </span>
            {form.webhookConfigured && (
              <span className="px-2 py-0.5 rounded-md bg-emerald-500/10 border border-emerald-500/30 text-emerald-300 text-[10px]">
                已配置
              </span>
            )}
          </div>
          <button
            type="button"
            disabled={testingChannel !== '' || !form.webhookConfigured}
            onClick={function handleTestClick() {
              handleTest(channelCode);
            }}
            className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-[11px] bg-[#0f131b] border border-[#2a3140] text-gray-300 hover:border-sky-500/60 hover:text-sky-300 disabled:opacity-40 active:scale-[0.98]"
          >
            {testingChannel === channelCode ? <Loader2 className="w-3 h-3 animate-spin" /> : <Send className="w-3 h-3" />}
            测试推送
          </button>
        </div>
        <div>
          <label className="block text-[11px] text-gray-500 mb-1">
            Webhook 地址{form.webhookConfigured ? `（当前：${form.webhookMasked}，留空保持不变）` : ''}
          </label>
          <input
            type="text"
            value={form.webhook}
            onChange={function handleWebhookChange(e) {
              handleChannelChange(channelKey, { webhook: e.target.value });
            }}
            placeholder={channelKey === 'dingtalk' ? 'https://oapi.dingtalk.com/robot/send?access_token=xxx' : 'https://open.feishu.cn/open-apis/bot/v2/hook/xxx'}
            className="w-full bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-xs text-white placeholder-gray-600 focus:outline-none"
          />
        </div>
        <div>
          <label className="block text-[11px] text-gray-500 mb-1">
            加签密钥（可选{form.secretConfigured ? '，已配置，留空保持不变' : ''}）
          </label>
          <input
            type="password"
            value={form.secret}
            onChange={function handleSecretChange(e) {
              handleChannelChange(channelKey, { secret: e.target.value });
            }}
            placeholder="机器人安全设置中的加签密钥，未启用加签可留空"
            className="w-full bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-xs text-white placeholder-gray-600 focus:outline-none"
          />
        </div>
      </div>
    );
  }

  // 注释：渲染底部操作与最近执行记录
  // 时间：2026/12/30 21:00
  function renderActions() {
    return (
      <div className="space-y-3">
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={handleSave}
            disabled={saving || loading}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold bg-gradient-to-r from-rose-600 to-amber-500 text-white hover:opacity-90 disabled:opacity-50 active:scale-[0.99]"
          >
            {saving ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Save className="w-3.5 h-3.5" />}
            保存配置
          </button>
          <button
            type="button"
            onClick={handleExecuteNow}
            disabled={executing || loading}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-medium bg-[#0f131b] border border-[#2a3140] text-gray-200 hover:border-amber-500/60 hover:text-amber-300 disabled:opacity-50 active:scale-[0.99]"
          >
            {executing ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Send className="w-3.5 h-3.5" />}
            {executing ? '正在预测并推送...' : '立即执行一次'}
          </button>
        </div>
        {lastPushTime && (
          <div className="rounded-lg bg-[#0f131b] border border-[#242b39] px-3 py-2 text-[11px] text-gray-400 space-y-1">
            <div>最近执行：{lastPushTime}</div>
            <div className="break-all">执行结果：{lastPushResult || '--'}</div>
          </div>
        )}
        <p className="text-[11px] text-gray-500">
          提示：保存配置后生效；测试推送使用已保存的 Webhook 配置发送消息；立即执行会按当前配置为所选彩种生成预测并推送到已启用渠道。
        </p>
      </div>
    );
  }

  // 注释：渲染面板完整内容
  // 时间：2026/12/30 21:00
  function renderContent() {
    if (loading) {
      return <div className="px-4 pb-4 text-xs text-gray-400">正在加载推送配置...</div>;
    }
    return (
      <div className="px-4 pb-4 space-y-4 border-t border-[#242b39] pt-4">
        {renderBasicConfig()}
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-3">
          {renderChannelCard('dingtalk', '钉钉机器人', dingtalk)}
          {renderChannelCard('feishu', '飞书机器人', feishu)}
        </div>
        {renderActions()}
      </div>
    );
  }

  return (
    <div className="rounded-2xl bg-[#161a22] border border-[#2a3140] overflow-hidden">
      {renderHeader()}
      {expanded && renderContent()}
    </div>
  );
}
