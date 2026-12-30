'use client';

import React, { useEffect, useState } from 'react';
import { BellRing, ChevronDown } from 'lucide-react';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import { useToast } from '@/components/common/ToastProvider';
import type { LotteryTypeMeta } from '@/lib/modules/lottery/models/response/lotteryType.response';
import type { PushConfigResponse } from '@/lib/modules/push/models/response/pushConfig.response';
import { PushChannelSettings } from './PushChannelSettings';
import { PushRuleList } from './PushRuleList';

interface PushSettingsPanelProps {
  types: LotteryTypeMeta[];
  onPredictionGenerated?: () => Promise<void> | void;
}

// 注释：定时预测推送配置面板容器 (渠道配置 + 多条推送规则)
// 时间：2026/12/30 22:00
export function PushSettingsPanel({ types, onPredictionGenerated }: PushSettingsPanelProps) {
  const { showToast } = useToast();
  const [expanded, setExpanded] = useState<boolean>(false);
  const [loading, setLoading] = useState<boolean>(true);
  const [config, setConfig] = useState<PushConfigResponse | null>(null);

  // 注释：加载推送渠道配置与推送规则列表
  // 时间：2026/12/30 22:00
  async function loadConfig(showLoading = false) {
    if (showLoading) {
      setLoading(true);
    }
    try {
      const res = await NetWorkController.getPushConfig();
      if (res?.code === 200 && res.data) {
        setConfig(res.data);
      } else if (showLoading) {
        showToast(res?.message || '加载推送配置失败', 'error');
      }
    } catch (err) {
      if (showLoading) {
        showToast(err instanceof Error ? err.message : '加载推送配置失败', 'error');
      }
    } finally {
      if (showLoading) {
        setLoading(false);
      }
    }
  }

  useEffect(function initPanel() {
    loadConfig(true);
  }, []);

  // 注释：重新加载配置（子组件变更后调用）
  // 时间：2026/12/30 22:00
  async function handleChanged() {
    await loadConfig(false);
  }

  // 注释：计算折叠态摘要文案
  // 时间：2026/12/30 22:00
  function getSummaryText(): string {
    if (!config) {
      return '加载中...';
    }
    const rules = config.rules || [];
    const enabledCount = rules.filter(function isEnabled(rule) {
      return rule.enabled;
    }).length;
    if (rules.length === 0) {
      return '暂无推送规则';
    }
    return `共 ${rules.length} 条规则 · 已启用 ${enabledCount} 条`;
  }

  // 注释：渲染面板头部
  // 时间：2026/12/30 22:00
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

  // 注释：渲染面板主体内容
  // 时间：2026/12/30 22:00
  function renderContent() {
    if (loading) {
      return <div className="px-4 pb-4 text-xs text-gray-400">正在加载推送配置...</div>;
    }
    if (!config) {
      return (
        <div className="px-4 pb-4 space-y-2">
          <p className="text-xs text-rose-300">推送配置加载失败</p>
          <button
            type="button"
            onClick={function handleRetry() {
              loadConfig(true);
            }}
            className="px-3 py-1.5 rounded-lg text-xs bg-rose-600 text-white"
          >
            重新加载
          </button>
        </div>
      );
    }
    return (
      <div className="px-4 pb-4 pt-4 space-y-5 border-t border-[#242b39]">
        <PushChannelSettings channels={config.channels || []} onSaved={handleChanged} />
        <div className="border-t border-[#242b39]" />
        <PushRuleList
          types={types}
          rules={config.rules || []}
          onChanged={handleChanged}
          onPredictionGenerated={onPredictionGenerated}
        />
        <p className="text-[11px] text-gray-500">
          提示：每个规则按所选星期与时间自动触发（每分钟检查一次，Redis 去重）；执行时会按规则配置生成预测并推送到已配置 Webhook 的所选渠道，预测结果同时记入预测历史。开奖数据同步后会自动核验预测是否中奖，中奖将通过已配置 Webhook 的推送渠道发送中奖通知。
        </p>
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
