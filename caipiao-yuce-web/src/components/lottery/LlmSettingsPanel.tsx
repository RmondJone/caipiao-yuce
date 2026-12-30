'use client';

import React, { useEffect, useState } from 'react';
import { Activity, CheckCircle2, KeyRound, Loader2, Save, XCircle } from 'lucide-react';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import { useToast } from '@/components/common/ToastProvider';
import { Switch } from '@/components/common/Switch';
import type { LlmProviderItem, LlmProvidersResponse } from '@/lib/modules/config/models/response/llmProviders.response';
import type { CheckLlmResponse } from '@/lib/modules/config/models/response/checkLlm.response';

interface ProviderFormState {
  baseUrl: string;
  modelName: string;
  apiKey: string;
}

const EMPTY_FORM: ProviderFormState = { baseUrl: '', modelName: '', apiKey: '' };

// 注释：大模型自由接入配置面板
// 时间：2026/12/30 10:00
export function LlmSettingsPanel() {
  const { showToast } = useToast();
  const [loading, setLoading] = useState<boolean>(true);
  const [llmEnabled, setLlmEnabled] = useState<boolean>(false);
  const [activeProvider, setActiveProvider] = useState<string>('DEEPSEEK');
  const [thinkingEffort, setThinkingEffort] = useState<string>('low');
  const [providers, setProviders] = useState<LlmProviderItem[]>([]);
  const [selectedProvider, setSelectedProvider] = useState<string>('DEEPSEEK');
  const [form, setForm] = useState<ProviderFormState>(EMPTY_FORM);
  const [testing, setTesting] = useState<boolean>(false);
  const [saving, setSaving] = useState<boolean>(false);
  const [togglingLlm, setTogglingLlm] = useState<boolean>(false);
  const [changingProvider, setChangingProvider] = useState<boolean>(false);
  const [changingEffort, setChangingEffort] = useState<boolean>(false);
  const [testResult, setTestResult] = useState<CheckLlmResponse | null>(null);

  const currentProvider = providers.find(function findProvider(item) {
    return item.provider === selectedProvider;
  });

  // 注释：加载大模型配置总览
  // 时间：2026/12/30 10:00
  async function loadProviders(preferProvider?: string) {
    setLoading(true);
    try {
      const res = await NetWorkController.getLlmProviders();
      if (res?.code !== 200 || !res.data) {
        showToast(res?.message || '加载大模型配置失败', 'error');
        return;
      }
      const data: LlmProvidersResponse = res.data;
      setProviders(data.providers || []);
      setLlmEnabled(Boolean(data.llmEnabled));
      setActiveProvider(data.activeProvider || 'DEEPSEEK');
      setThinkingEffort(data.thinkingEffort || 'low');
      const targetCode = preferProvider || data.activeProvider || data.providers?.[0]?.provider || 'DEEPSEEK';
      setSelectedProvider(targetCode);
      const target = (data.providers || []).find(function match(item) {
        return item.provider === targetCode;
      });
      setForm({
        baseUrl: target?.baseUrl || '',
        modelName: target?.modelName || '',
        apiKey: '',
      });
    } catch (err) {
      showToast(err instanceof Error ? err.message : '加载大模型配置失败', 'error');
    } finally {
      setLoading(false);
    }
  }

  useEffect(function initPanel() {
    loadProviders();
  }, []);

  // 注释：切换当前编辑的厂商并回填表单
  // 时间：2026/12/30 10:00
  function handleSelectProvider(provider: LlmProviderItem) {
    setSelectedProvider(provider.provider);
    setForm({
      baseUrl: provider.baseUrl || provider.defaultBaseUrl,
      modelName: provider.modelName || provider.defaultModel,
      apiKey: '',
    });
    setTestResult(null);
  }

  // 注释：保存单项配置
  // 时间：2026/12/30 10:00
  async function saveConfig(configKey: string, configValue: string, isEncrypted: number) {
    const res = await NetWorkController.saveSystemConfig({
      configKey,
      configGroup: 'LLM',
      configValue,
      isEncrypted,
    });
    if (res?.code !== 200) {
      throw new Error(res?.message || `保存配置 ${configKey} 失败`);
    }
  }

  // 注释：保存当前大模型接入配置
  // 时间：2026/12/30 10:00
  async function handleSave() {
    if (!currentProvider) {
      return;
    }
    setSaving(true);
    try {
      await saveConfig(currentProvider.baseUrlConfigKey, form.baseUrl.trim() || currentProvider.defaultBaseUrl, 0);
      await saveConfig(currentProvider.modelConfigKey, form.modelName.trim() || currentProvider.defaultModel, 0);
      const apiKey = form.apiKey.trim();
      if (apiKey && !apiKey.includes('*')) {
        await saveConfig(currentProvider.apiKeyConfigKey, apiKey, 1);
      }
      showToast('大模型配置已保存并热更新', 'success');
      await loadProviders(selectedProvider);
    } catch (err) {
      showToast(err instanceof Error ? err.message : '保存失败', 'error');
    } finally {
      setSaving(false);
    }
  }

  // 注释：切换大模型融合总开关并立即保存生效
  // 时间：2026/12/30 18:00
  async function handleToggleLlm(checked: boolean) {
    setLlmEnabled(checked);
    setTogglingLlm(true);
    try {
      await saveConfig('LLM_ENABLED', String(checked), 0);
      showToast(checked ? '大模型融合预测已开启并立即生效' : '大模型融合预测已关闭并立即生效', 'success');
    } catch (err) {
      setLlmEnabled(!checked);
      showToast(err instanceof Error ? err.message : '切换大模型开关失败', 'error');
    } finally {
      setTogglingLlm(false);
    }
  }

  // 注释：切换默认调用厂商并立即保存生效
  // 时间：2026/12/30 18:00
  async function handleChangeActiveProvider(nextProvider: string) {
    const previous = activeProvider;
    setActiveProvider(nextProvider);
    setChangingProvider(true);
    try {
      await saveConfig('LLM_PROVIDER', nextProvider, 0);
      showToast('默认调用厂商已切换并立即生效', 'success');
    } catch (err) {
      setActiveProvider(previous);
      showToast(err instanceof Error ? err.message : '切换默认厂商失败', 'error');
    } finally {
      setChangingProvider(false);
    }
  }

  // 注释：切换大模型思考强度并立即保存生效
  // 时间：2026/12/30 17:45
  async function handleChangeThinkingEffort(nextEffort: string) {
    const previous = thinkingEffort;
    setThinkingEffort(nextEffort);
    setChangingEffort(true);
    try {
      await saveConfig('LLM_THINKING_EFFORT', nextEffort, 0);
      showToast('思考强度已更新并立即生效', 'success');
    } catch (err) {
      setThinkingEffort(previous);
      showToast(err instanceof Error ? err.message : '切换思考强度失败', 'error');
    } finally {
      setChangingEffort(false);
    }
  }

  // 注释：测试当前表单配置的连通性
  // 时间：2026/12/30 10:00
  async function handleTest() {
    if (!currentProvider) {
      return;
    }
    setTesting(true);
    setTestResult(null);
    try {
      const apiKey = form.apiKey.trim();
      const res = await NetWorkController.checkLlm({
        provider: selectedProvider,
        apiKey: apiKey && !apiKey.includes('*') ? apiKey : undefined,
        modelName: form.modelName.trim() || undefined,
        baseUrl: form.baseUrl.trim() || undefined,
      });
      if (res?.code === 200 && res.data) {
        setTestResult(res.data);
        showToast(res.data.available ? '大模型连通正常' : '大模型连接失败', res.data.available ? 'success' : 'error');
      } else {
        showToast(res?.message || '检测失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '检测请求失败', 'error');
    } finally {
      setTesting(false);
    }
  }

  // 注释：渲染厂商选择卡片列表
  // 时间：2026/12/30 10:00
  function renderProviderList() {
    return (
      <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-7 gap-2">
        {providers.map(function renderProvider(provider) {
          const selected = provider.provider === selectedProvider;
          const isActive = provider.provider === activeProvider;
          return (
            <button
              key={provider.provider}
              type="button"
              onClick={function handleClick() {
                handleSelectProvider(provider);
              }}
              className={`rounded-xl border px-3 py-3 text-left transition-all ${
                selected ? 'bg-rose-600/15 border-rose-500' : 'bg-[#10141c] border-[#242b39] hover:border-[#3b4559]'
              }`}
            >
              <div className="flex items-center justify-between gap-1 mb-1.5">
                <span className="text-xs font-semibold text-gray-100">{provider.displayName}</span>
                {provider.apiKeyConfigured ? <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400" /> : <KeyRound className="w-3.5 h-3.5 text-gray-600" />}
              </div>
              <div className="text-[10px] text-gray-500 truncate">{provider.apiKeyConfigured ? '已配置 Key' : '未配置 Key'}</div>
              {isActive && <div className="mt-1 text-[10px] text-amber-300">当前启用厂商</div>}
            </button>
          );
        })}
      </div>
    );
  }

  // 注释：渲染全局开关与当前厂商选择
  // 时间：2026/12/30 10:00
  function renderGlobalSwitch() {
    return (
      <div className="flex flex-col sm:flex-row sm:flex-wrap sm:items-center sm:justify-between gap-4 rounded-2xl bg-[#161a22] border border-[#2a3140] p-4">
        <div className="space-y-1">
          <div className="text-sm font-semibold text-white flex items-center gap-2">
            <Activity className="w-4 h-4 text-amber-400" />
            大模型融合预测总开关
          </div>
          <p className="text-[11px] text-gray-500">
            开启后，生成预测时会调用当前启用厂商的大模型进行融合分析；未配置 Key 或调用失败时自动降级为本地统计结果。开关与默认厂商切换后立即生效，无需额外保存。思考强度会按当前厂商/模型自动适配为对应参数，不支持的模型自动忽略。
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-4 sm:gap-5">
          <div className="flex items-center gap-2.5">
            <Switch
              checked={llmEnabled}
              disabled={togglingLlm}
              ariaLabel="大模型融合预测总开关"
              onChange={handleToggleLlm}
            />
            <span className={`text-xs font-medium ${llmEnabled ? 'text-emerald-300' : 'text-gray-400'}`}>
              {togglingLlm ? '切换中...' : (llmEnabled ? '已开启' : '已关闭')}
            </span>
          </div>
          <div className="flex items-center gap-2">
            <span className="text-xs text-gray-500">默认调用厂商</span>
            <select
              value={activeProvider}
              disabled={changingProvider}
              onChange={function handleActiveChange(e) {
                handleChangeActiveProvider(e.target.value);
              }}
              className="bg-[#0f131b] border border-[#2a3140] rounded-lg px-3 py-1.5 text-xs text-white focus:outline-none focus:border-rose-500 disabled:opacity-50"
            >
              {providers.map(function renderOption(provider) {
                return <option key={provider.provider} value={provider.provider}>{provider.displayName}</option>;
              })}
            </select>
          </div>
          <div className="flex items-center gap-2">
            <span className="text-xs text-gray-500">思考强度</span>
            <select
              value={thinkingEffort}
              disabled={changingEffort}
              onChange={function handleEffortChange(e) {
                handleChangeThinkingEffort(e.target.value);
              }}
              className="bg-[#0f131b] border border-[#2a3140] rounded-lg px-3 py-1.5 text-xs text-white focus:outline-none focus:border-rose-500 disabled:opacity-50"
            >
              <option value="low">low（默认，更快更省）</option>
              <option value="medium">medium</option>
              <option value="high">high（更充分但更慢）</option>
            </select>
          </div>
        </div>
      </div>
    );
  }

  // 注释：渲染当前选中厂商的编辑表单
  // 时间：2026/12/30 10:00
  function renderProviderForm() {
    if (!currentProvider) {
      return null;
    }
    return (
      <div className="rounded-2xl bg-[#161a22] border border-[#2a3140] p-4 sm:p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h3 className="text-sm font-semibold text-white">
            编辑 {currentProvider.displayName} 接入参数
          </h3>
          <span className="text-[11px] text-gray-500">
            支持 OpenAI 兼容 / Anthropic 兼容 / Gemini 原生协议，按 Base URL 自动识别
          </span>
        </div>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div>
            <label className="block text-[11px] text-gray-500 mb-1">API Base URL</label>
            <input
              type="text"
              value={form.baseUrl}
              onChange={function handleBaseUrl(e) {
                setForm({ ...form, baseUrl: e.target.value });
              }}
              placeholder={currentProvider.defaultBaseUrl}
              className="w-full bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-sm text-white placeholder-gray-600 focus:outline-none"
            />
          </div>
          <div>
            <label className="block text-[11px] text-gray-500 mb-1">模型名称</label>
            <input
              type="text"
              value={form.modelName}
              onChange={function handleModel(e) {
                setForm({ ...form, modelName: e.target.value });
              }}
              placeholder={currentProvider.defaultModel}
              className="w-full bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-sm text-white placeholder-gray-600 focus:outline-none"
            />
          </div>
          <div className="md:col-span-2">
            <label className="block text-[11px] text-gray-500 mb-1">
              API Key {currentProvider.apiKeyConfigured ? `（已配置：${currentProvider.apiKeyMasked}，留空则不修改）` : '（尚未配置）'}
            </label>
            <input
              type="password"
              value={form.apiKey}
              onChange={function handleApiKey(e) {
                setForm({ ...form, apiKey: e.target.value });
              }}
              placeholder={currentProvider.apiKeyConfigured ? '输入新 Key 可覆盖原配置' : '请输入 API Key'}
              autoComplete="new-password"
              className="w-full bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-sm text-white placeholder-gray-600 focus:outline-none"
            />
          </div>
        </div>
        {renderTestResult()}
        <div className="grid grid-cols-1 sm:flex sm:flex-wrap sm:items-center gap-2 sm:gap-3">
          <button
            type="button"
            onClick={handleTest}
            disabled={testing}
            className="inline-flex items-center justify-center gap-2 px-4 py-2.5 sm:py-2 rounded-lg text-sm font-medium bg-[#0f131b] border border-[#2a3140] text-gray-200 hover:border-sky-500/60 hover:text-sky-200 disabled:opacity-50 active:scale-[0.99]"
          >
            {testing ? <Loader2 className="w-4 h-4 animate-spin" /> : <Activity className="w-4 h-4" />}
            {testing ? '正在测试连通性...' : '测试连通性'}
          </button>
          <button
            type="button"
            onClick={handleSave}
            disabled={saving}
            className="inline-flex items-center justify-center gap-2 px-5 py-2.5 sm:py-2 rounded-lg text-sm font-semibold bg-gradient-to-r from-rose-600 to-amber-500 text-white hover:opacity-90 disabled:opacity-50 active:scale-[0.99]"
          >
            {saving ? <Loader2 className="w-4 h-4 animate-spin" /> : <Save className="w-4 h-4" />}
            {saving ? '正在保存...' : '保存配置'}
          </button>
        </div>
      </div>
    );
  }

  // 注释：渲染连通性测试结果
  // 时间：2026/12/30 10:00
  function renderTestResult() {
    if (!testResult) {
      return null;
    }
    return (
      <div className={`rounded-xl border px-4 py-3 text-xs space-y-1 ${
        testResult.available ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-200' : 'bg-rose-500/10 border-rose-500/30 text-rose-200'
      }`}>
        <div className="flex items-center gap-2 font-medium">
          {testResult.available ? <CheckCircle2 className="w-4 h-4" /> : <XCircle className="w-4 h-4" />}
          {testResult.message}
        </div>
        <div className="text-[11px] opacity-80">
          厂商：{testResult.provider} · 模型：{testResult.modelName} · 耗时：{testResult.responseTimeMs} ms
        </div>
        <div className="text-[11px] opacity-70 break-all">Base URL：{testResult.baseUrl}</div>
      </div>
    );
  }

  if (loading) {
    return <div className="p-10 text-center text-sm text-gray-400">正在加载大模型配置...</div>;
  }

  return (
    <div className="space-y-5">
      {renderGlobalSwitch()}
      <div className="space-y-2">
        <div className="text-xs text-gray-500">选择要接入/编辑的大模型厂商</div>
        {renderProviderList()}
      </div>
      {renderProviderForm()}
    </div>
  );
}
