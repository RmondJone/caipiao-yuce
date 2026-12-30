'use client';

import React, { useEffect, useState } from 'react';
import { BrainCircuit, ChevronDown, History, Loader2, Sparkles, Trash2, Wand2 } from 'lucide-react';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import { useToast } from '@/components/common/ToastProvider';
import { Switch } from '@/components/common/Switch';
import type { LotteryTypeMeta } from '@/lib/modules/lottery/models/response/lotteryType.response';
import type { PredictGenerateResponse } from '@/lib/modules/prediction/models/response/predictGenerate.response';
import type { PredictionRecordItem } from '@/lib/modules/prediction/models/response/predictionHistory.response';
import { NumberBall, resolveBallTone } from './NumberBall';
import { PredictionHistoryModal } from './PredictionHistoryModal';
import { PushSettingsPanel } from './PushSettingsPanel';

interface PredictionPanelProps {
  types: LotteryTypeMeta[];
}

const HISTORY_SIZE = 5;

// 注释：号码预测面板 (本地统计 + 大模型融合)
// 时间：2026/12/30 10:00
export function PredictionPanel({ types }: PredictionPanelProps) {
  const { showToast } = useToast();
  const [selectedType, setSelectedType] = useState<string>(types[0]?.code || 'SSQ');
  const [targetIssue, setTargetIssue] = useState<string>('');
  const [prompt, setPrompt] = useState<string>('');
  const [llmHistoryCount, setLlmHistoryCount] = useState<number>(200);
  const [includeLlm, setIncludeLlm] = useState<boolean>(true);
  const [candidateCount, setCandidateCount] = useState<number>(5);
  const [generating, setGenerating] = useState<boolean>(false);
  const [result, setResult] = useState<PredictGenerateResponse | null>(null);
  const [historyList, setHistoryList] = useState<PredictionRecordItem[]>([]);
  const [historyPage, setHistoryPage] = useState<number>(1);
  const [historyTotalPages, setHistoryTotalPages] = useState<number>(1);
  const [historyLoading, setHistoryLoading] = useState<boolean>(false);
  const [detailItem, setDetailItem] = useState<PredictionRecordItem | null>(null);
  const [clearConfirm, setClearConfirm] = useState<boolean>(false);
  const [clearing, setClearing] = useState<boolean>(false);

  const currentType = types.find(function matchType(item) {
    return item.code === selectedType;
  }) || types[0];

  // 注释：加载当前彩种的预测历史
  // 时间：2026/12/30 10:00
  async function loadHistory(typeCode: string, pageNo: number, silent = false) {
    if (!silent) {
      setHistoryLoading(true);
    }
    try {
      const res = await NetWorkController.getPredictionHistory({
        lotteryType: typeCode,
        page: pageNo,
        size: HISTORY_SIZE,
      });
      if (res?.code === 200 && res.data) {
        setHistoryList(res.data.list || []);
        setHistoryTotalPages(Math.max(1, res.data.pages || 1));
      }
    } catch (err) {
      if (!silent) {
        showToast(err instanceof Error ? err.message : '加载预测历史失败', 'error');
      }
    } finally {
      if (!silent) {
        setHistoryLoading(false);
      }
    }
  }

  useEffect(function loadHistoryOnTypeChange() {
    setResult(null);
    setDetailItem(null);
    setClearConfirm(false);
    loadHistory(selectedType, historyPage);
  }, [selectedType, historyPage]);

  // 注释：定时推送或立即执行生成预测后刷新预测历史
  // 时间：2026/12/30 23:40
  async function handlePushPredictionGenerated() {
    setHistoryPage(1);
    await loadHistory(selectedType, 1, true);
  }

  // 注释：窗口重新聚焦或页面重新可见时静默刷新预测历史（覆盖后台定时推送）
  // 时间：2026/12/30 23:40
  useEffect(function refreshHistoryOnFocus() {
    function handleWindowFocus() {
      loadHistory(selectedType, historyPage, true);
    }
    function handleVisibilityChange() {
      if (document.visibilityState === 'visible') {
        loadHistory(selectedType, historyPage, true);
      }
    }
    window.addEventListener('focus', handleWindowFocus);
    document.addEventListener('visibilitychange', handleVisibilityChange);
    return function cleanupListeners() {
      window.removeEventListener('focus', handleWindowFocus);
      document.removeEventListener('visibilitychange', handleVisibilityChange);
    };
  }, [selectedType, historyPage]);

  // 注释：定时推送可能在后台生成新记录，每分钟静默刷新一次预测历史
  // 时间：2026/12/30 23:45
  useEffect(function pollHistoryPeriodically() {
    const timer = window.setInterval(function refreshHistory() {
      loadHistory(selectedType, historyPage, true);
    }, 60000);
    return function cleanupTimer() {
      window.clearInterval(timer);
    };
  }, [selectedType, historyPage]);

  // 注释：请求生成下期预测
  // 时间：2026/12/30 10:00
  async function handleGenerate() {
    setGenerating(true);
    try {
      const res = await NetWorkController.generatePrediction({
        lotteryType: selectedType,
        targetIssue: targetIssue.trim() || undefined,
        includeLlm,
        candidateCount,
        prompt: prompt.trim() || undefined,
        llmHistoryCount,
      });
      if (res?.code === 200 && res.data) {
        setResult(res.data);
        showToast('预测生成成功', 'success');
        await loadHistory(selectedType, 1);
        setHistoryPage(1);
      } else {
        showToast(res?.message || '预测生成失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '预测请求失败', 'error');
    } finally {
      setGenerating(false);
    }
  }

  // 注释：一键清空当前彩种的预测历史
  // 时间：2026/12/30 18:00
  async function handleClearHistory() {
    setClearing(true);
    try {
      const res = await NetWorkController.clearPredictionHistory({ lotteryType: selectedType });
      if (res?.code === 200) {
        showToast('预测历史已清空', 'success');
        setClearConfirm(false);
        setHistoryPage(1);
        setHistoryList([]);
        setHistoryTotalPages(1);
        setDetailItem(null);
        await loadHistory(selectedType, 1);
      } else {
        showToast(res?.message || '清空预测历史失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '清空请求失败', 'error');
    } finally {
      setClearing(false);
    }
  }

  // 注释：渲染预测参数工具栏
  // 时间：2026/12/30 10:00
  function renderToolbar() {
    return (
      <div className="rounded-2xl bg-[#161a22] border border-[#2a3140] p-4 space-y-4">
        <div className="grid grid-cols-2 sm:flex sm:flex-wrap sm:items-center gap-2">
          {types.map(function renderTypeButton(item) {
            const active = item.code === selectedType;
            return (
              <button
                key={item.code}
                type="button"
                onClick={function handleSelect() {
                  setSelectedType(item.code);
                  setHistoryPage(1);
                }}
                className={`px-4 py-2 rounded-lg text-sm font-medium border transition-all active:scale-[0.98] ${
                  active ? 'bg-rose-600/20 border-rose-500 text-rose-200' : 'bg-[#0f131b] border-[#2a3140] text-gray-400 hover:text-white'
                }`}
              >
                {item.displayName}
              </button>
            );
          })}
        </div>
        <div className="grid grid-cols-2 sm:flex sm:flex-wrap sm:items-end gap-3 sm:gap-4">
          <div className="col-span-2 sm:col-span-1">
            <label className="block text-[11px] text-gray-500 mb-1">目标期号 (可选，默认自动推算下期)</label>
            <input
              type="text"
              inputMode="numeric"
              value={targetIssue}
              onChange={function handleChange(e) {
                setTargetIssue(e.target.value.replace(/\D/g, '').slice(0, 7));
              }}
              placeholder="如 2026151"
              className="w-full sm:w-40 bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2.5 sm:py-2 text-base sm:text-sm text-white placeholder-gray-600 focus:outline-none"
            />
          </div>
          <div>
            <label className="block text-[11px] text-gray-500 mb-1">本地候选注数</label>
            <select
              value={candidateCount}
              onChange={function handleCountChange(e) {
                setCandidateCount(Number(e.target.value));
              }}
              className="w-full sm:w-auto bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2.5 sm:py-2 text-base sm:text-sm text-white focus:outline-none"
            >
              {[3, 5, 8, 10].map(function renderOption(count) {
                return <option key={count} value={count}>{count} 注</option>;
              })}
            </select>
          </div>
          {renderHistoryCountInput()}
          <div className="col-span-2 sm:col-span-1 sm:self-end">
            <label className="block text-[11px] text-gray-500 mb-1 text-center sm:text-left">启用大模型融合分析</label>
            <div className="flex items-center justify-center sm:justify-start gap-2 h-11 sm:h-[38px]">
              <Switch
                checked={includeLlm}
                ariaLabel="启用大模型融合分析"
                onChange={function handleToggleLlm(checked) {
                  setIncludeLlm(checked);
                }}
              />
              <span className={`text-xs font-medium ${includeLlm ? 'text-amber-300' : 'text-gray-400'}`}>
                {includeLlm ? '已开启' : '已关闭'}
              </span>
            </div>
          </div>
          <button
            type="button"
            onClick={handleGenerate}
            disabled={generating}
            className="col-span-2 sm:col-span-1 sm:ml-auto inline-flex items-center justify-center gap-2 px-5 py-2.5 rounded-lg text-sm font-semibold bg-gradient-to-r from-rose-600 to-amber-500 text-white hover:opacity-90 disabled:opacity-50 active:scale-[0.99]"
          >
            {generating ? <Loader2 className="w-4 h-4 animate-spin" /> : <Wand2 className="w-4 h-4" />}
            {generating ? '正在分析历史数据...' : '生成下期预测'}
          </button>
        </div>
        {renderPromptInput()}
        <p className="text-[11px] text-gray-500">{currentType?.description}</p>
      </div>
    );
  }

  // 注释：渲染 LLM 分析最近期数配置输入框
  // 时间：2026/12/30 18:45
  function renderHistoryCountInput() {
    return (
      <>
        <div className="col-span-2 sm:col-span-1">
          <label className="block text-[11px] text-gray-500 mb-1">LLM 分析最近期数 (建议 200)</label>
          <input
            type="number"
            min={10}
            max={5000}
            step={10}
            disabled={!includeLlm}
            value={llmHistoryCount}
            onChange={function handleHistoryCountChange(e) {
              const next = Number(e.target.value);
              if (!Number.isFinite(next)) {
                setLlmHistoryCount(200);
                return;
              }
              setLlmHistoryCount(Math.max(1, Math.min(5000, Math.floor(next))));
            }}
            className="w-full sm:w-32 bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2.5 sm:py-2 text-base sm:text-sm text-white placeholder-gray-600 focus:outline-none disabled:opacity-50"
          />
        </div>
        {includeLlm && llmHistoryCount > 200 && (
          <p className="col-span-2 text-[11px] text-amber-300/90 leading-relaxed">
            当前配置 {llmHistoryCount} 期，超过建议的 200 期：上下文过长会导致 LLM 分析准确度下降、可信度降低，请谨慎使用。
          </p>
        )}
      </>
    );
  }

  // 注释：渲染自定义预测提示词输入框
  // 时间：2026/12/30 17:30
  function renderPromptInput() {
    return (
      <div>
        <label className="block text-[11px] text-gray-500 mb-1">
          预测提示词 (可选，仅启用大模型融合时生效，如：重点关注冷号回补，蓝球优先选择小号)
        </label>
        <textarea
          value={prompt}
          maxLength={2000}
          rows={2}
          disabled={!includeLlm}
          onChange={function handlePromptChange(e) {
            setPrompt(e.target.value);
          }}
          placeholder="请输入你希望大模型优先考虑的分析角度或选号偏好"
          className="w-full bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-sm text-white placeholder-gray-600 focus:outline-none resize-y disabled:opacity-50"
        />
      </div>
    );
  }

  // 注释：渲染推荐号码展示行
  // 时间：2026/12/30 10:00
  function renderNumberRow(typeCode: string, front: number[], back: number[], size: 'sm' | 'md' | 'lg' = 'md') {
    const frontTone = resolveBallTone(typeCode, 'front');
    const backTone = resolveBallTone(typeCode, 'back');
    return (
      <div className="flex flex-wrap items-center gap-1.5">
        {front.map(function renderFront(num) {
          return <NumberBall key={`f-${num}`} number={num} tone={frontTone} size={size} />;
        })}
        <span className="text-gray-600 mx-0.5">+</span>
        {back.map(function renderBack(num) {
          return <NumberBall key={`b-${num}`} number={num} tone={backTone} size={size} />;
        })}
      </div>
    );
  }

  // 注释：渲染预测结果主卡片
  // 时间：2026/12/30 10:00
  function renderResult() {
    if (!result) {
      return null;
    }
    return (
      <div className="space-y-4">
        <div className="rounded-2xl bg-gradient-to-br from-[#221826] via-[#161a22] to-[#161a22] border border-rose-500/30 p-4 sm:p-5 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h3 className="text-base font-bold text-white flex items-center gap-2">
              <Sparkles className="w-4 h-4 text-amber-400" />
              {result.lotteryTypeName} 第 {result.targetIssue || '下'} 期 综合推荐
            </h3>
            <span className="text-[11px] text-gray-500">样本 {result.sampleCount} 期 · 记录 #{result.predictionId}</span>
          </div>
          {renderNumberRow(result.lotteryType, result.recommendedFrontNumbers, result.recommendedBackNumbers, 'lg')}
          <p className="text-xs text-gray-400">{result.localEngineDesc}</p>
          {result.llmHistoryWarning && (
            <div className="rounded-xl bg-amber-500/10 border border-amber-500/30 px-3 py-2 text-[11px] text-amber-200">
              {result.llmHistoryWarning}
            </div>
          )}
          {result.llmUsed && result.llmResult ? renderLlmCard() : renderLlmFallback()}
          <p className="text-[11px] text-amber-300/80 leading-relaxed border-t border-[#2a3140] pt-3">{result.disclaimer}</p>
        </div>
        {renderLocalCandidates()}
        {renderStatsSummary()}
      </div>
    );
  }

  // 注释：渲染大模型分析结果卡片
  // 时间：2026/12/30 10:00
  function renderLlmCard() {
    if (!result || !result.llmResult) {
      return null;
    }
    const llm = result.llmResult;
    return (
      <div className="rounded-xl bg-[#10141c] border border-sky-500/30 p-4 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-sky-300">
            <BrainCircuit className="w-4 h-4" />
            大模型融合结论 · {llm.provider} / {llm.model}
          </span>
          <span className="px-2 py-0.5 rounded-md bg-sky-500/15 text-sky-300 text-[11px]">置信度 {llm.confidence}%</span>
        </div>
        {renderNumberRow(result.lotteryType, llm.frontNumbers, llm.backNumbers, 'md')}
        <p className="text-xs text-gray-300 leading-relaxed whitespace-pre-wrap">{llm.reasoning || '暂无分析说明'}</p>
        {llm.alternatives && llm.alternatives.length > 0 && renderAlternatives()}
        {renderResultLlmReply()}
      </div>
    );
  }

  // 注释：渲染预测结果中的提示词与大模型原始回复
  // 时间：2026/12/30 17:30
  function renderResultLlmReply() {
    if (!result) {
      return null;
    }
    if (!result.llmPrompt && !result.llmReply) {
      return null;
    }
    return (
      <div className="space-y-2 border-t border-[#2a3140] pt-3">
        {result.llmPrompt && (
          <p className="text-[11px] text-gray-400">
            <span className="text-gray-500">预测提示词：</span>
            {result.llmPrompt}
          </p>
        )}
        {result.llmReply && (
          <details className="text-[11px] text-gray-400">
            <summary className="cursor-pointer text-gray-500 hover:text-gray-300">查看大模型原始回复</summary>
            <p className="mt-1.5 text-gray-300 leading-relaxed whitespace-pre-wrap break-words">{result.llmReply}</p>
          </details>
        )}
      </div>
    );
  }

  // 注释：渲染大模型备选组合
  // 时间：2026/12/30 10:00
  function renderAlternatives() {
    if (!result?.llmResult?.alternatives?.length) {
      return null;
    }
    return (
      <div className="space-y-2 border-t border-[#2a3140] pt-3">
        <div className="text-[11px] text-gray-500">大模型备选组合</div>
        {result.llmResult.alternatives.map(function renderAlt(alt, index) {
          return (
            <div key={index} className="flex items-center gap-2">
              <span className="text-[11px] text-gray-500">备选 {index + 1}</span>
              {renderNumberRow(result.lotteryType, alt.frontNumbers, alt.backNumbers, 'sm')}
            </div>
          );
        })}
      </div>
    );
  }

  // 注释：渲染未使用大模型时的提示
  // 时间：2026/12/30 10:00
  function renderLlmFallback() {
    if (!result?.llmError && !result?.llmReply) {
      return null;
    }
    return (
      <div className="rounded-xl bg-amber-500/10 border border-amber-500/30 px-3 py-2.5 space-y-2 text-xs text-amber-200">
        {result.llmError && <p>{result.llmError}</p>}
        {result.llmPrompt && (
          <p className="text-[11px] text-amber-100/80">
            <span className="text-amber-300/70">预测提示词：</span>
            {result.llmPrompt}
          </p>
        )}
        {result.llmReply && (
          <details className="text-[11px] text-amber-100/80">
            <summary className="cursor-pointer text-amber-300/80 hover:text-amber-200">查看大模型原始回复</summary>
            <p className="mt-1.5 leading-relaxed whitespace-pre-wrap break-words">{result.llmReply}</p>
          </details>
        )}
      </div>
    );
  }

  // 注释：渲染本地算法候选列表
  // 时间：2026/12/30 10:00
  function renderLocalCandidates() {
    if (!result) {
      return null;
    }
    return (
      <div className="rounded-2xl bg-[#161a22] border border-[#2a3140] p-4 space-y-3">
        <h4 className="text-sm font-semibold text-white">本地统计引擎候选 ({result.localCandidates.length} 注)</h4>
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-3">
          {result.localCandidates.map(function renderCandidate(candidate, index) {
            return (
              <div key={`${candidate.strategy}-${index}`} className="rounded-xl bg-[#10141c] border border-[#242b39] p-3 space-y-2">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-medium text-gray-200">
                    {index + 1}. {candidate.strategyName}
                  </span>
                  <span className="text-amber-300 font-mono">评分 {candidate.score}</span>
                </div>
                {renderNumberRow(result.lotteryType, candidate.frontNumbers, candidate.backNumbers, 'sm')}
                <p className="text-[11px] text-gray-500">{candidate.explanation}</p>
              </div>
            );
          })}
        </div>
      </div>
    );
  }

  // 注释：渲染冷热号统计摘要
  // 时间：2026/12/30 10:00
  function renderStatsSummary() {
    if (!result) {
      return null;
    }
    const hotFront = [...result.frontStats].sort(function byFreq(a, b) {
      return b.frequency - a.frequency;
    }).slice(0, 6);
    const coldFront = [...result.frontStats].sort(function byOmission(a, b) {
      return b.omission - a.omission;
    }).slice(0, 6);
    return (
      <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
        {renderStatsBox('前区高频号码', hotFront, 'frequency')}
        {renderStatsBox('前区高遗漏号码', coldFront, 'omission')}
      </div>
    );
  }

  // 注释：渲染单个统计摘要盒
  // 时间：2026/12/30 10:00
  function renderStatsBox(title: string, stats: PredictGenerateResponse['frontStats'], metric: 'frequency' | 'omission') {
    return (
      <div className="rounded-xl bg-[#161a22] border border-[#2a3140] p-3.5">
        <div className="text-gray-400 mb-2">{title}</div>
        <div className="flex flex-wrap gap-2">
          {stats.map(function renderStat(item) {
            return (
              <span key={item.number} className="px-2 py-1 rounded-md bg-[#10141c] border border-[#242b39] text-gray-300 font-mono">
                {String(item.number).padStart(2, '0')}
                <span className="text-gray-500 ml-1">
                  {metric === 'frequency' ? `${item.frequency}次` : `漏${item.omission}`}
                </span>
              </span>
            );
          })}
        </div>
      </div>
    );
  }

  // 注释：渲染历史开奖号码与命中高亮
  // 时间：2026/12/30 18:00
  function renderDrawCompareBalls(
    typeCode: string,
    front: number[],
    back: number[],
    matchedFront: number[],
    matchedBack: number[]
  ) {
    const frontTone = resolveBallTone(typeCode, 'front');
    const backTone = resolveBallTone(typeCode, 'back');
    return (
      <div className="flex flex-wrap items-center gap-1.5">
        {front.map(function renderFront(num) {
          const matched = matchedFront.includes(num);
          return <NumberBall key={`df-${num}`} number={num} tone={frontTone} size="sm" matched={matched} dim={!matched} />;
        })}
        <span className="text-gray-600">+</span>
        {back.map(function renderBack(num) {
          const matched = matchedBack.includes(num);
          return <NumberBall key={`db-${num}`} number={num} tone={backTone} size="sm" matched={matched} dim={!matched} />;
        })}
      </div>
    );
  }

  // 注释：渲染预测记录的开奖/中奖状态标记
  // 时间：2026/12/30 18:00
  function renderHistoryStatus(item: PredictionRecordItem) {
    if (!item.drawn) {
      return (
        <span className="px-2 py-0.5 rounded bg-amber-500/10 border border-amber-500/30 text-amber-300 text-[11px]">未开奖</span>
      );
    }
    if (item.won) {
      return (
        <span className="px-2 py-0.5 rounded bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 text-[11px]">
          已中奖 · {item.prizeLevel || '中奖'}
        </span>
      );
    }
    return (
      <span className="px-2 py-0.5 rounded bg-gray-500/10 border border-[#2a3140] text-gray-400 text-[11px]">未中奖</span>
    );
  }

  // 注释：点击历史记录打开详情弹窗，并异步加载包含完整 LLM 提示词的详情
  // 时间：2026/12/30 18:30
  async function handleOpenDetail(item: PredictionRecordItem) {
    setDetailItem(item);
    try {
      const res = await NetWorkController.getPredictionDetail({ id: item.id });
      if (res?.code === 200 && res.data) {
        setDetailItem(function updateDetail(current) {
          return current && current.id === item.id ? res.data as PredictionRecordItem : current;
        });
      }
    } catch {
      // 详情接口失败时降级使用列表数据展示
    }
  }

  // 注释：渲染预测列表记录上的 LLM 回复区域（提示词 + 回复内容 + 失败原因）
  // 时间：2026/12/30 17:30
  function renderHistoryLlmReply(item: PredictionRecordItem) {
    const reply = item.llmReply || item.llmReasoning;
    const showError = Boolean(item.llmError && item.llmError !== '本次未请求大模型融合');
    if (!item.llmPrompt && !reply && !showError) {
      return null;
    }
    return (
      <div className="rounded-lg bg-[#10141c] border border-sky-500/20 p-2.5 space-y-1.5">
        <div className="flex flex-wrap items-center justify-between gap-2 text-[11px]">
          <span className="inline-flex items-center gap-1 text-sky-300 font-medium">
            <BrainCircuit className="w-3 h-3" />
            LLM 回复
          </span>
          <span className="text-gray-500 truncate">
            {item.llmUsed
              ? `${item.llmProvider || '--'}${item.llmModel ? ` / ${item.llmModel}` : ''}`
              : (reply ? '回复解析失败，已降级为本地算法' : '')}
          </span>
        </div>
        {item.llmPrompt && (
          <p className="text-[11px] text-gray-400 break-words">
            <span className="text-gray-500">预测提示词：</span>
            {item.llmPrompt}
          </p>
        )}
        {reply && (
          <p className="text-[11px] text-gray-300 leading-relaxed whitespace-pre-wrap line-clamp-3 break-words">{reply}</p>
        )}
        {item.llmAlternatives && item.llmAlternatives.length > 0 && (
          <div className="space-y-1 border-t border-[#242b39] pt-1.5">
            <div className="text-[11px] text-gray-500">大模型备选组合 ({item.llmAlternatives.length} 注)</div>
            {item.llmAlternatives.map(function renderAlt(alt, index) {
              return (
                <div key={index} className="flex flex-wrap items-center gap-2">
                  <span className="text-[11px] text-gray-500">备选 {index + 1}</span>
                  {renderNumberRow(item.lotteryType, alt.frontNumbers, alt.backNumbers, 'sm')}
                </div>
              );
            })}
          </div>
        )}
        {showError && <p className="text-[11px] text-amber-300/90 break-words">{item.llmError}</p>}
      </div>
    );
  }

  // 注释：渲染单条预测历史记录
  // 时间：2026/12/30 18:00
  function renderHistoryItem(item: PredictionRecordItem) {
    return (
      <div key={item.id}>
        <button
          type="button"
          onClick={function handleClick() {
            handleOpenDetail(item);
          }}
          className="w-full text-left px-4 py-3 space-y-2 hover:bg-[#141922] transition-colors"
        >
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
            <div className="flex flex-wrap items-center gap-2">
              <span className="text-gray-200 font-medium">
                {item.lotteryTypeName} · 第 {item.targetIssue || '--'} 期
              </span>
              {renderHistoryStatus(item)}
              {item.drawn && item.drawDate && <span className="text-[11px] text-gray-500">开奖日 {item.drawDate}</span>}
            </div>
            <span className="text-gray-500">
              {item.llmUsed ? `LLM ${item.llmProvider || ''}${item.llmConfidence ? ` · ${item.llmConfidence}%` : ''}` : '本地算法'}
              {' · '}
              {item.createTime || ''}
            </span>
          </div>
          <div className="space-y-1.5">
            <div className="flex flex-wrap items-center gap-2">
              <span className="text-[11px] text-gray-500 w-14 shrink-0">预测号码</span>
              {renderNumberRow(item.lotteryType, item.frontNumbers, item.backNumbers, 'sm')}
            </div>
            {item.drawn && item.drawFrontNumbers ? (
              <div className="flex flex-wrap items-center gap-2">
                <span className="text-[11px] text-gray-500 w-14 shrink-0">开奖号码</span>
                {renderDrawCompareBalls(
                  item.lotteryType,
                  item.drawFrontNumbers,
                  item.drawBackNumbers || [],
                  item.matchedFrontNumbers || [],
                  item.matchedBackNumbers || []
                )}
                <span className="text-[11px] text-gray-400">
                  命中 {item.matchedFrontCount ?? 0} + {item.matchedBackCount ?? 0}
                </span>
              </div>
            ) : (
              <div className="text-[11px] text-gray-500 pl-16">该期尚未开奖，开奖后自动展示开奖号码与中奖结果</div>
            )}
          </div>
          {item.drawn && item.won && item.prizeRule && <p className="text-[11px] text-emerald-300/80">{item.prizeRule}</p>}
          {renderHistoryLlmReply(item)}
          <div className="flex items-center justify-end gap-1 text-[11px] text-gray-500 pt-0.5">
            点击弹窗查看详情
            <ChevronDown className="w-3.5 h-3.5" />
          </div>
        </button>
      </div>
    );
  }

  // 注释：渲染清空历史操作区
  // 时间：2026/12/30 18:00
  function renderHistoryActions() {
    if (clearConfirm) {
      return (
        <div className="flex flex-wrap items-center gap-2">
          <span className="text-[11px] text-rose-300">确认清空{currentType?.displayName}预测历史？</span>
          <button
            type="button"
            onClick={handleClearHistory}
            disabled={clearing}
            className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-[11px] font-medium bg-rose-600 text-white disabled:opacity-50 active:scale-[0.98]"
          >
            {clearing ? <Loader2 className="w-3 h-3 animate-spin" /> : <Trash2 className="w-3 h-3" />}
            确认清空
          </button>
          <button
            type="button"
            onClick={function handleCancelClear() {
              setClearConfirm(false);
            }}
            disabled={clearing}
            className="px-3 py-1.5 rounded-lg text-[11px] text-gray-400 hover:text-white disabled:opacity-50"
          >
            取消
          </button>
        </div>
      );
    }
    return (
      <button
        type="button"
        onClick={function handleAskClear() {
          setClearConfirm(true);
        }}
        disabled={historyList.length === 0 || historyLoading}
        className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-[11px] bg-[#0f131b] border border-[#2a3140] text-gray-400 hover:border-rose-500/60 hover:text-rose-300 disabled:opacity-40 active:scale-[0.98]"
      >
        <Trash2 className="w-3 h-3" />
        清空历史
      </button>
    );
  }

  // 注释：渲染预测历史记录表格
  // 时间：2026/12/30 10:00
  function renderHistory() {
    return (
      <div className="rounded-2xl bg-[#161a22] border border-[#2a3140] overflow-hidden">
        <div className="px-4 py-3 border-b border-[#2a3140] flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <History className="w-4 h-4 text-gray-400" />
            <h3 className="text-sm font-semibold text-white">我的预测历史</h3>
          </div>
          {renderHistoryActions()}
        </div>
        {historyLoading ? (
          <div className="p-6 text-center text-xs text-gray-400">正在加载...</div>
        ) : historyList.length === 0 ? (
          <div className="p-6 text-center text-xs text-gray-500">暂无预测记录</div>
        ) : (
          <div className="divide-y divide-[#202632]">{historyList.map(renderHistoryItem)}</div>
        )}
        {historyTotalPages > 1 && (
          <div className="px-4 py-3 border-t border-[#2a3140] flex items-center justify-center gap-3 text-xs">
            <button
              type="button"
              disabled={historyPage <= 1}
              onClick={function handlePrev() {
                setHistoryPage(historyPage - 1);
              }}
              className="px-4 py-2 rounded-lg bg-[#11151d] border border-[#2a3140] text-gray-300 disabled:opacity-40"
            >
              上一页
            </button>
            <span className="text-gray-400">第 {historyPage} / {historyTotalPages} 页</span>
            <button
              type="button"
              disabled={historyPage >= historyTotalPages}
              onClick={function handleNext() {
                setHistoryPage(historyPage + 1);
              }}
              className="px-4 py-2 rounded-lg bg-[#11151d] border border-[#2a3140] text-gray-300 disabled:opacity-40"
            >
              下一页
            </button>
          </div>
        )}
      </div>
    );
  }

  return (
    <div className="space-y-5">
      {renderToolbar()}
      <PushSettingsPanel types={types} onPredictionGenerated={handlePushPredictionGenerated} />
      {renderResult()}
      {renderHistory()}
      <PredictionHistoryModal
        item={detailItem}
        onClose={function handleCloseDetail() {
          setDetailItem(null);
        }}
      />
    </div>
  );
}
