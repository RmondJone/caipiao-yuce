'use client';

import React, { useState } from 'react';
import { BellRing, Loader2, Pencil, Plus, Send, Trash2, X } from 'lucide-react';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import { useToast } from '@/components/common/ToastProvider';
import { Switch } from '@/components/common/Switch';
import type { LotteryTypeMeta } from '@/lib/modules/lottery/models/response/lotteryType.response';
import type { PushRuleItem } from '@/lib/modules/push/models/response/pushConfig.response';
import { TimeWheelPicker } from './TimeWheelPicker';

interface PushRuleListProps {
  types: LotteryTypeMeta[];
  rules: PushRuleItem[];
  onChanged: () => Promise<void> | void;
  onPredictionGenerated?: () => Promise<void> | void;
}

interface RuleFormState {
  id?: number;
  name: string;
  enabled: boolean;
  weekdays: number[];
  pushTime: string;
  lotteryTypes: string[];
  includeLlm: boolean;
  candidateCount: number;
  llmHistoryCount: number;
  channels: string[];
}

const WEEKDAY_OPTIONS = [
  { value: 1, label: '周一' },
  { value: 2, label: '周二' },
  { value: 3, label: '周三' },
  { value: 4, label: '周四' },
  { value: 5, label: '周五' },
  { value: 6, label: '周六' },
  { value: 7, label: '周日' },
];

const CHANNEL_OPTIONS = [
  { value: 'DINGTALK', label: '钉钉' },
  { value: 'FEISHU', label: '飞书' },
];

const CANDIDATE_OPTIONS = [3, 5, 8, 10];

const EMPTY_RULE_FORM: RuleFormState = {
  name: '每日预测',
  enabled: true,
  weekdays: [1, 2, 3, 4, 5, 6, 7],
  pushTime: '09:00',
  lotteryTypes: ['SSQ', 'DLT'],
  includeLlm: true,
  candidateCount: 5,
  llmHistoryCount: 200,
  channels: ['DINGTALK'],
};

// 注释：定时预测推送规则列表与编辑组件
// 时间：2026/12/30 22:00
export function PushRuleList({ types, rules, onChanged, onPredictionGenerated }: PushRuleListProps) {
  const { showToast } = useToast();
  const [editorOpen, setEditorOpen] = useState<boolean>(false);
  const [form, setForm] = useState<RuleFormState>(EMPTY_RULE_FORM);
  const [saving, setSaving] = useState<boolean>(false);
  const [deletingId, setDeletingId] = useState<number | null>(null);
  const [confirmDeleteId, setConfirmDeleteId] = useState<number | null>(null);
  const [executingId, setExecutingId] = useState<number | null>(null);

  // 注释：格式化星期展示文案
  // 时间：2026/12/30 22:00
  function formatWeekdays(weekdays: number[]): string {
    const valid = WEEKDAY_OPTIONS.filter(function filterDay(item) {
      return weekdays.includes(item.value);
    });
    if (valid.length === 7) {
      return '每天';
    }
    return valid.map(function toLabel(item) {
      return item.label;
    }).join('、') || '--';
  }

  // 注释：格式化渠道展示文案
  // 时间：2026/12/30 22:00
  function formatChannels(channels: string[]): string {
    const labels = CHANNEL_OPTIONS.filter(function filterChannel(item) {
      return channels.includes(item.value);
    }).map(function toLabel(item) {
      return item.label;
    });
    return labels.join('、') || '--';
  }

  // 注释：获取彩种显示名称
  // 时间：2026/12/30 22:00
  function getTypeName(code: string): string {
    const found = types.find(function matchType(item) {
      return item.code === code;
    });
    if (found) {
      return found.displayName;
    }
    return code === 'SSQ' ? '双色球' : code === 'DLT' ? '超级大乐透' : code;
  }

  // 注释：切换数组字段中的某个值
  // 时间：2026/12/30 22:00
  function toggleFormValue(field: 'weekdays' | 'lotteryTypes' | 'channels', value: number | string) {
    setForm(function update(prev) {
      const current = prev[field] as Array<number | string>;
      if (current.includes(value)) {
        const next = current.filter(function remove(item) {
          return item !== value;
        });
        return { ...prev, [field]: next };
      }
      const next = [...current, value];
      if (field === 'weekdays') {
        next.sort(function sortNumber(a, b) {
          return Number(a) - Number(b);
        });
      }
      return { ...prev, [field]: next };
    });
  }

  // 注释：打开新增规则表单
  // 时间：2026/12/30 22:00
  function handleOpenCreate() {
    setForm({ ...EMPTY_RULE_FORM, weekdays: [...EMPTY_RULE_FORM.weekdays], lotteryTypes: [...EMPTY_RULE_FORM.lotteryTypes], channels: [...EMPTY_RULE_FORM.channels] });
    setEditorOpen(true);
  }

  // 注释：打开编辑规则表单
  // 时间：2026/12/30 22:00
  function handleOpenEdit(rule: PushRuleItem) {
    setForm({
      id: rule.id,
      name: rule.name,
      enabled: rule.enabled,
      weekdays: [...rule.weekdays],
      pushTime: rule.pushTime || '09:00',
      lotteryTypes: [...rule.lotteryTypes],
      includeLlm: rule.includeLlm,
      candidateCount: rule.candidateCount || 5,
      llmHistoryCount: rule.llmHistoryCount || 200,
      channels: rule.channels.length > 0 ? [rule.channels[0]] : ['DINGTALK'],
    });
    setEditorOpen(true);
  }

  // 注释：关闭规则编辑表单
  // 时间：2026/12/30 22:00
  function handleCancelEdit() {
    setEditorOpen(false);
    setForm(EMPTY_RULE_FORM);
  }

  // 注释：保存新增或编辑的规则
  // 时间：2026/12/30 22:00
  async function handleSaveRule() {
    if (!form.name.trim()) {
      showToast('请填写规则名称', 'error');
      return;
    }
    if (form.weekdays.length === 0) {
      showToast('请至少选择一天推送', 'error');
      return;
    }
    if (form.lotteryTypes.length === 0) {
      showToast('请至少选择一个预测彩种', 'error');
      return;
    }
    if (form.channels.length !== 1) {
      showToast('请选择一个推送渠道', 'error');
      return;
    }
    setSaving(true);
    try {
      const res = await NetWorkController.savePushRule({
        id: form.id,
        name: form.name.trim(),
        enabled: form.enabled,
        weekdays: form.weekdays,
        pushTime: form.pushTime,
        lotteryTypes: form.lotteryTypes,
        includeLlm: form.includeLlm,
        candidateCount: form.candidateCount,
        llmHistoryCount: form.llmHistoryCount,
        channels: form.channels,
      });
      if (res?.code === 200) {
        showToast(form.id ? '推送规则已更新' : '推送规则已新增', 'success');
        setEditorOpen(false);
        setForm(EMPTY_RULE_FORM);
        await onChanged();
      } else {
        showToast(res?.message || '保存推送规则失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '保存推送规则失败', 'error');
    } finally {
      setSaving(false);
    }
  }

  // 注释：切换规则启用状态
  // 时间：2026/12/30 22:00
  async function handleToggleEnabled(rule: PushRuleItem) {
    try {
      const res = await NetWorkController.savePushRule({
        id: rule.id,
        name: rule.name,
        enabled: !rule.enabled,
        weekdays: rule.weekdays,
        pushTime: rule.pushTime,
        lotteryTypes: rule.lotteryTypes,
        includeLlm: rule.includeLlm,
        candidateCount: rule.candidateCount,
        llmHistoryCount: rule.llmHistoryCount || 200,
        channels: rule.channels.length > 0 ? [rule.channels[0]] : ['DINGTALK'],
      });
      if (res?.code === 200) {
        showToast(!rule.enabled ? '规则已启用' : '规则已停用', 'success');
        await onChanged();
      } else {
        showToast(res?.message || '切换规则状态失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '切换规则状态失败', 'error');
    }
  }

  // 注释：删除推送规则
  // 时间：2026/12/30 22:00
  async function handleDeleteRule(id: number) {
    setDeletingId(id);
    try {
      const res = await NetWorkController.deletePushRule({ id });
      if (res?.code === 200) {
        showToast('推送规则已删除', 'success');
        setConfirmDeleteId(null);
        await onChanged();
      } else {
        showToast(res?.message || '删除推送规则失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '删除推送规则失败', 'error');
    } finally {
      setDeletingId(null);
    }
  }

  // 注释：立即执行指定规则
  // 时间：2026/12/30 22:00
  async function handleExecuteRule(rule: PushRuleItem) {
    setExecutingId(rule.id);
    try {
      const res = await NetWorkController.executePush({ ruleId: rule.id });
      if (res?.code === 200 && res.data) {
        showToast(res.data.message || (res.data.success ? '执行成功' : '执行失败'), res.data.success ? 'success' : 'error');
        await onChanged();
        if (onPredictionGenerated) {
          await onPredictionGenerated();
        }
      } else {
        showToast(res?.message || '执行预测推送失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '执行预测推送失败', 'error');
    } finally {
      setExecutingId(null);
    }
  }

  // 注释：渲染规则表单的基础设置区
  // 时间：2026/12/30 22:00
  function renderEditorBasics() {
    return (
      <div className="space-y-3">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div>
            <label className="block text-[11px] text-gray-500 mb-1">规则名称</label>
            <input
              type="text"
              value={form.name}
              onChange={function handleNameChange(e) {
                setForm({ ...form, name: e.target.value });
              }}
              maxLength={64}
              placeholder="如：每周一三五预测"
              className="w-full bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-sm text-white placeholder-gray-600 focus:outline-none"
            />
          </div>
          <div>
            <label className="block text-[11px] text-gray-500 mb-1">推送时间 (Asia/Shanghai)</label>
            <TimeWheelPicker
              value={form.pushTime}
              onChange={function handleTimeChange(nextTime) {
                setForm({ ...form, pushTime: nextTime });
              }}
            />
          </div>
        </div>
        <div>
          <label className="block text-[11px] text-gray-500 mb-1.5">推送星期 (可多选)</label>
          <div className="flex flex-wrap gap-2">
            {WEEKDAY_OPTIONS.map(function renderDay(item) {
              const active = form.weekdays.includes(item.value);
              return (
                <button
                  key={item.value}
                  type="button"
                  onClick={function handleToggle() {
                    toggleFormValue('weekdays', item.value);
                  }}
                  className={`px-3 py-1.5 rounded-lg text-xs font-medium border transition-all active:scale-[0.98] ${
                    active ? 'bg-rose-600/20 border-rose-500 text-rose-200' : 'bg-[#0f131b] border-[#2a3140] text-gray-400 hover:text-white'
                  }`}
                >
                  {item.label}
                </button>
              );
            })}
          </div>
        </div>
      </div>
    );
  }

  // 注释：渲染规则表单的彩种渠道与开关区
  // 时间：2026/12/30 22:00
  function renderEditorOptions() {
    return (
      <div className="space-y-3">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div>
            <label className="block text-[11px] text-gray-500 mb-1.5">预测彩种</label>
            <div className="flex flex-wrap gap-2">
              {types.map(function renderTypeChip(item) {
                const active = form.lotteryTypes.includes(item.code);
                return (
                  <button
                    key={item.code}
                    type="button"
                    onClick={function handleToggle() {
                      toggleFormValue('lotteryTypes', item.code);
                    }}
                    className={`px-3 py-1.5 rounded-lg text-xs font-medium border transition-all active:scale-[0.98] ${
                      active ? 'bg-amber-500/15 border-amber-500 text-amber-200' : 'bg-[#0f131b] border-[#2a3140] text-gray-400 hover:text-white'
                    }`}
                  >
                    {item.displayName}
                  </button>
                );
              })}
            </div>
          </div>
          <div>
            <label className="block text-[11px] text-gray-500 mb-1.5">推送渠道（二选一）</label>
            <div className="flex flex-wrap gap-2">
              {CHANNEL_OPTIONS.map(function renderChannel(item) {
                const active = form.channels.includes(item.value);
                return (
                  <button
                    key={item.value}
                    type="button"
                    onClick={function handleSelect() {
                      setForm({ ...form, channels: [item.value] });
                    }}
                    className={`px-3 py-1.5 rounded-lg text-xs font-medium border transition-all active:scale-[0.98] ${
                      active ? 'bg-sky-500/15 border-sky-500 text-sky-200' : 'bg-[#0f131b] border-[#2a3140] text-gray-400 hover:text-white'
                    }`}
                  >
                    {item.label}
                  </button>
                );
              })}
            </div>
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-4">
          <div>
            <label className="block text-[11px] text-gray-500 mb-1">本地候选注数</label>
            <select
              value={form.candidateCount}
              onChange={function handleCountChange(e) {
                setForm({ ...form, candidateCount: Number(e.target.value) });
              }}
              className="bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-sm text-white focus:outline-none"
            >
              {CANDIDATE_OPTIONS.map(function renderOption(count) {
                return <option key={count} value={count}>{count} 注</option>;
              })}
            </select>
          </div>
          {renderLlmHistoryCountField()}
          <div className="pt-4">
            <div className="flex items-center gap-2">
              <Switch
                checked={form.includeLlm}
                ariaLabel="该规则启用大模型融合"
                onChange={function handleToggleLlm(checked) {
                  setForm({ ...form, includeLlm: checked });
                }}
              />
              <span className={`text-xs font-medium ${form.includeLlm ? 'text-amber-300' : 'text-gray-400'}`}>
                大模型融合 {form.includeLlm ? '已开启' : '已关闭'}
              </span>
            </div>
          </div>
          <div className="pt-4">
            <div className="flex items-center gap-2">
              <Switch
                checked={form.enabled}
                ariaLabel="该规则启用状态"
                onChange={function handleToggleEnabledState(checked) {
                  setForm({ ...form, enabled: checked });
                }}
              />
              <span className={`text-xs font-medium ${form.enabled ? 'text-emerald-300' : 'text-gray-400'}`}>
                规则 {form.enabled ? '启用' : '停用'}
              </span>
            </div>
          </div>
        </div>
      </div>
    );
  }

  // 注释：渲染推送规则的 LLM 分析期数配置
  // 时间：2026/12/30 18:55
  function renderLlmHistoryCountField() {
    return (
      <div>
        <label className="block text-[11px] text-gray-500 mb-1">LLM 分析期数 (建议 200)</label>
        <input
          type="number"
          min={10}
          max={5000}
          step={10}
          disabled={!form.includeLlm}
          value={form.llmHistoryCount}
          onChange={function handleHistoryCountChange(e) {
            const next = Number(e.target.value);
            if (!Number.isFinite(next)) {
              setForm({ ...form, llmHistoryCount: 200 });
              return;
            }
            setForm({ ...form, llmHistoryCount: Math.max(1, Math.min(5000, Math.floor(next))) });
          }}
          className="w-32 bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-sm text-white focus:outline-none disabled:opacity-50"
        />
        {form.includeLlm && form.llmHistoryCount > 200 && (
          <p className="mt-1 text-[11px] text-amber-300/90">超过 200 期，LLM 分析准确度与可信度会降低</p>
        )}
      </div>
    );
  }

  // 注释：渲染规则编辑表单
  // 时间：2026/12/30 22:00
  function renderRuleEditor() {
    if (!editorOpen) {
      return null;
    }
    return (
      <div className="rounded-xl bg-[#10141c] border border-rose-500/30 p-4 space-y-4">
        <div className="flex items-center justify-between gap-2">
          <h4 className="text-sm font-semibold text-white">{form.id ? '编辑推送规则' : '新增推送规则'}</h4>
          <button
            type="button"
            onClick={handleCancelEdit}
            className="p-1 rounded-md text-gray-400 hover:text-white"
            aria-label="关闭规则编辑"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
        {renderEditorBasics()}
        {renderEditorOptions()}
        <div className="flex flex-wrap items-center gap-2 pt-1">
          <button
            type="button"
            onClick={handleSaveRule}
            disabled={saving}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-xs font-semibold bg-gradient-to-r from-rose-600 to-amber-500 text-white hover:opacity-90 disabled:opacity-50 active:scale-[0.99]"
          >
            {saving ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Send className="w-3.5 h-3.5" />}
            {form.id ? '保存修改' : '创建规则'}
          </button>
          <button
            type="button"
            onClick={handleCancelEdit}
            disabled={saving}
            className="px-4 py-2 rounded-lg text-xs text-gray-400 hover:text-white disabled:opacity-50"
          >
            取消
          </button>
        </div>
      </div>
    );
  }

  // 注释：渲染单条规则的删除确认区
  // 时间：2026/12/30 22:00
  function renderDeleteConfirm(rule: PushRuleItem) {
    if (confirmDeleteId !== rule.id) {
      return null;
    }
    return (
      <div className="flex flex-wrap items-center gap-2">
        <span className="text-[11px] text-rose-300">确认删除规则「{rule.name}」？</span>
        <button
          type="button"
          onClick={function handleConfirmDelete() {
            handleDeleteRule(rule.id);
          }}
          disabled={deletingId === rule.id}
          className="inline-flex items-center gap-1 px-2.5 py-1 rounded-md text-[11px] bg-rose-600 text-white disabled:opacity-50 active:scale-[0.98]"
        >
          {deletingId === rule.id ? <Loader2 className="w-3 h-3 animate-spin" /> : <Trash2 className="w-3 h-3" />}
          确认删除
        </button>
        <button
          type="button"
          onClick={function handleCancelDelete() {
            setConfirmDeleteId(null);
          }}
          className="px-2.5 py-1 rounded-md text-[11px] text-gray-400 hover:text-white"
        >
          取消
        </button>
      </div>
    );
  }

  // 注释：渲染单条规则卡片
  // 时间：2026/12/30 22:00
  function renderRuleItem(rule: PushRuleItem) {
    return (
      <div key={rule.id} className="rounded-xl bg-[#10141c] border border-[#242b39] p-3.5 space-y-2.5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex flex-wrap items-center gap-2">
            <Switch
              checked={rule.enabled}
              ariaLabel={`启用规则 ${rule.name}`}
              onChange={function handleToggle() {
                handleToggleEnabled(rule);
              }}
            />
            <span className="text-sm font-semibold text-white">{rule.name}</span>
            <span className={`px-2 py-0.5 rounded-md text-[10px] border ${
              rule.enabled
                ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-300'
                : 'bg-gray-500/10 border-[#2a3140] text-gray-400'
            }`}>
              {rule.enabled ? '已启用' : '已停用'}
            </span>
          </div>
          <div className="flex flex-wrap items-center gap-1.5">
            <button
              type="button"
              onClick={function handleExecuteClick() {
                handleExecuteRule(rule);
              }}
              disabled={executingId === rule.id}
              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-[11px] bg-[#0f131b] border border-[#2a3140] text-gray-300 hover:border-amber-500/60 hover:text-amber-300 disabled:opacity-50 active:scale-[0.98]"
            >
              {executingId === rule.id ? <Loader2 className="w-3 h-3 animate-spin" /> : <Send className="w-3 h-3" />}
              立即执行
            </button>
            <button
              type="button"
              onClick={function handleEditClick() {
                handleOpenEdit(rule);
              }}
              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-[11px] bg-[#0f131b] border border-[#2a3140] text-gray-300 hover:border-sky-500/60 hover:text-sky-300 active:scale-[0.98]"
            >
              <Pencil className="w-3 h-3" />
              编辑
            </button>
            <button
              type="button"
              onClick={function handleAskDelete() {
                setConfirmDeleteId(rule.id);
              }}
              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-[11px] bg-[#0f131b] border border-[#2a3140] text-gray-300 hover:border-rose-500/60 hover:text-rose-300 active:scale-[0.98]"
            >
              <Trash2 className="w-3 h-3" />
              删除
            </button>
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-[11px] text-gray-400">
          <span className="text-amber-300 font-medium">{formatWeekdays(rule.weekdays)} · {rule.pushTime}</span>
          <span>彩种：{rule.lotteryTypes.map(getTypeName).join('、') || '--'}</span>
          <span>渠道：{formatChannels(rule.channels)}</span>
          <span>候选 {rule.candidateCount} 注 · 大模型{rule.includeLlm ? `开启（分析 ${rule.llmHistoryCount || 200} 期）` : '关闭'}</span>
        </div>
        {rule.lastPushTime && (
          <div className="rounded-lg bg-[#0f131b] border border-[#242b39] px-3 py-2 text-[11px] text-gray-400 space-y-0.5">
            <div>最近执行：{rule.lastPushTime}</div>
            <div className="break-all">执行结果：{rule.lastPushResult || '--'}</div>
          </div>
        )}
        {renderDeleteConfirm(rule)}
      </div>
    );
  }

  // 注释：渲染规则列表区域
  // 时间：2026/12/30 22:00
  function renderRules() {
    return (
      <div className="space-y-3">
        <div className="flex items-center justify-between gap-2">
          <h4 className="text-xs font-semibold text-gray-200 flex items-center gap-1.5">
            <BellRing className="w-3.5 h-3.5 text-amber-400" />
            定时推送规则 ({rules.length})
          </h4>
          <button
            type="button"
            onClick={handleOpenCreate}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-[11px] font-medium bg-[#0f131b] border border-[#2a3140] text-gray-200 hover:border-amber-500/60 hover:text-amber-300 active:scale-[0.98]"
          >
            <Plus className="w-3.5 h-3.5" />
            新增规则
          </button>
        </div>
        {renderRuleEditor()}
        {rules.length === 0 && !editorOpen && (
          <div className="rounded-xl bg-[#10141c] border border-dashed border-[#2a3140] p-5 text-center text-xs text-gray-500">
            暂无推送规则，点击「新增规则」创建每日或每周预测推送
          </div>
        )}
        <div className="space-y-2.5">
          {rules.map(renderRuleItem)}
        </div>
      </div>
    );
  }

  return <div>{renderRules()}</div>;
}
