'use client';

import React, { useState } from 'react';
import { BarChart3, BookOpen, Loader2 } from 'lucide-react';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import { useToast } from '@/components/common/ToastProvider';
import type { LotteryTypeMeta } from '@/lib/modules/lottery/models/response/lotteryType.response';
import type { UserNumberItem } from '@/lib/modules/number/models/response/userNumber.response';
import type { MatchHistoryResponse, MatchRecordItem } from '@/lib/modules/match/models/response/matchHistory.response';
import { NumberBall, resolveBallTone } from './NumberBall';
import { NumberPicker } from './NumberPicker';
import { NumberBookPickerModal } from './NumberBookPickerModal';

interface HistoryMatchPanelProps {
  types: LotteryTypeMeta[];
}

// 注释：历史号码匹配统计面板
// 时间：2026/12/30 10:00
// 作者：郭翰林
export function HistoryMatchPanel({ types }: HistoryMatchPanelProps) {
  const { showToast } = useToast();
  const [selectedType, setSelectedType] = useState<string>(types[0]?.code || 'SSQ');
  const [frontNumbers, setFrontNumbers] = useState<number[]>([]);
  const [backNumbers, setBackNumbers] = useState<number[]>([]);
  const [lastN, setLastN] = useState<string>('100');
  const [minFrontMatch, setMinFrontMatch] = useState<number>(0);
  const [minBackMatch, setMinBackMatch] = useState<number>(0);
  const [matching, setMatching] = useState<boolean>(false);
  const [result, setResult] = useState<MatchHistoryResponse | null>(null);
  const [pickerOpen, setPickerOpen] = useState<boolean>(false);

  const currentType = types.find(function matchType(item) {
    return item.code === selectedType;
  }) || types[0];

  // 注释：切换彩种并重置号码
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function handleSelectType(typeCode: string) {
    setSelectedType(typeCode);
    setFrontNumbers([]);
    setBackNumbers([]);
    setResult(null);
  }

  // 注释：从号码簿导入选中的号码
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  function handleImportFromBook(item: UserNumberItem) {
    setSelectedType(item.lotteryType);
    setFrontNumbers([...item.frontNumbers]);
    setBackNumbers([...item.backNumbers]);
    setResult(null);
    showToast(`已从号码簿导入${item.note ? `「${item.note}」` : '号码'}`, 'success');
  }

  // 注释：提交历史匹配查询
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  async function handleMatch() {
    if (frontNumbers.length < currentType.frontCount || backNumbers.length < currentType.backCount) {
      showToast(`请至少选择 ${currentType.frontCount} 个${currentType.frontLabel}和 ${currentType.backCount} 个${currentType.backLabel}`, 'error');
      return;
    }
    setMatching(true);
    try {
      const res = await NetWorkController.matchHistory({
        lotteryType: selectedType,
        frontNumbers,
        backNumbers,
        lastN: Number(lastN) || 0,
        minFrontMatch,
        minBackMatch,
      });
      if (res?.code === 200 && res.data) {
        setResult(res.data);
      } else {
        showToast(res?.message || '匹配查询失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '匹配请求失败', 'error');
    } finally {
      setMatching(false);
    }
  }

  // 注释：渲染彩种切换条
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderTypeBar() {
    return (
      <div className="flex flex-wrap items-center gap-2">
        {types.map(function renderType(item) {
          const active = item.code === selectedType;
          return (
            <button
              key={item.code}
              type="button"
              onClick={function handleClick() {
                handleSelectType(item.code);
              }}
              className={`px-4 py-2 rounded-lg text-sm font-medium border transition-all ${
                active ? 'bg-rose-600/20 border-rose-500 text-rose-200' : 'bg-[#161a22] border-[#2a3140] text-gray-400 hover:text-white'
              }`}
            >
              {item.displayName}
            </button>
          );
        })}
      </div>
    );
  }

  // 注释：渲染匹配范围与过滤条件
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderOptions() {
    return (
      <div className="grid grid-cols-2 sm:flex sm:flex-wrap sm:items-end gap-3 sm:gap-4">
        <div className="col-span-2 sm:col-span-1">
          <label className="block text-[11px] text-gray-500 mb-1">匹配最近 N 期 (0 表示全部历史)</label>
          <input
            type="number"
            inputMode="numeric"
            min={0}
            value={lastN}
            onChange={function handleLastN(e) {
              setLastN(e.target.value);
            }}
            className="w-full sm:w-36 bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2.5 sm:py-2 text-base sm:text-sm text-white focus:outline-none"
          />
        </div>
        <div>
          <label className="block text-[11px] text-gray-500 mb-1">最小{currentType.frontLabel}命中</label>
          <select
            value={minFrontMatch}
            onChange={function handleMinFront(e) {
              setMinFrontMatch(Number(e.target.value));
            }}
            className="w-full sm:w-auto bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2.5 sm:py-2 text-base sm:text-sm text-white focus:outline-none"
          >
            {Array.from({ length: currentType.frontCount + 1 }, function build(_, index) {
              return index;
            }).map(function renderOption(value) {
              return <option key={value} value={value}>{value} 个</option>;
            })}
          </select>
        </div>
        <div>
          <label className="block text-[11px] text-gray-500 mb-1">最小{currentType.backLabel}命中</label>
          <select
            value={minBackMatch}
            onChange={function handleMinBack(e) {
              setMinBackMatch(Number(e.target.value));
            }}
            className="w-full sm:w-auto bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2.5 sm:py-2 text-base sm:text-sm text-white focus:outline-none"
          >
            {Array.from({ length: currentType.backCount + 1 }, function build(_, index) {
              return index;
            }).map(function renderOption(value) {
              return <option key={value} value={value}>{value} 个</option>;
            })}
          </select>
        </div>
        <button
          type="button"
          onClick={handleMatch}
          disabled={matching}
          className="col-span-2 sm:col-span-1 sm:ml-auto inline-flex items-center justify-center gap-2 px-5 py-2.5 rounded-lg text-sm font-semibold bg-gradient-to-r from-rose-600 to-amber-500 text-white hover:opacity-90 disabled:opacity-50 active:scale-[0.99]"
        >
          {matching ? <Loader2 className="w-4 h-4 animate-spin" /> : <BarChart3 className="w-4 h-4" />}
          {matching ? '正在比对历史...' : '开始历史匹配'}
        </button>
      </div>
    );
  }

  // 注释：渲染号码簿导入入口
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  function renderBookImportBar() {
    return (
      <div className="flex flex-wrap items-center justify-between gap-2">
        <p className="text-[11px] text-gray-500">可手动选号，或从号码簿一键导入已保存的号码组合</p>
        <button
          type="button"
          onClick={function handleOpenPicker() {
            setPickerOpen(true);
          }}
          className="inline-flex items-center justify-center gap-1.5 px-4 py-2 rounded-lg text-xs font-medium bg-[#0f131b] border border-[#2a3140] text-amber-200 hover:border-amber-500/60 active:scale-[0.99]"
        >
          <BookOpen className="w-3.5 h-3.5" />
          从号码簿选择
        </button>
      </div>
    );
  }

  // 注释：渲染匹配结果概览卡片
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderSummary(resultData: MatchHistoryResponse) {
    const items = [
      { label: '历史总期数', value: resultData.totalDraws },
      { label: '本次比对期数', value: resultData.scopeDraws },
      { label: '至少命中1个的期数', value: resultData.anyMatchCount },
      { label: '满足过滤条件期数', value: resultData.matchedCount },
      { label: `${currentType.frontLabel}最高命中`, value: resultData.maxFrontMatch },
      { label: `${currentType.backLabel}最高命中`, value: resultData.maxBackMatch },
    ];
    return (
      <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-3">
        {items.map(function renderItem(item) {
          return (
            <div key={item.label} className="rounded-xl bg-[#161a22] border border-[#2a3140] px-3 py-3">
              <div className="text-[11px] text-gray-500 mb-1">{item.label}</div>
              <div className="text-xl font-bold text-amber-300 font-mono">{item.value}</div>
            </div>
          );
        })}
      </div>
    );
  }

  // 注释：渲染命中组合分布
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderDistribution(resultData: MatchHistoryResponse) {
    return (
      <div className="rounded-2xl bg-[#161a22] border border-[#2a3140] p-4 space-y-3">
        <h3 className="text-sm font-semibold text-white">命中组合分布</h3>
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-2">
          {resultData.distribution.map(function renderDist(item) {
            const isHigh = item.frontMatch >= Math.max(1, Math.ceil(currentType.frontCount / 2));
            return (
              <div
                key={`${item.frontMatch}-${item.backMatch}`}
                className={`rounded-xl px-3 py-2.5 border text-xs flex items-center justify-between ${
                  isHigh ? 'bg-amber-500/10 border-amber-500/30' : 'bg-[#10141c] border-[#242b39]'
                }`}
              >
                <span className="text-gray-300">{item.label}</span>
                <span className={`font-mono font-bold ${isHigh ? 'text-amber-300' : 'text-gray-200'}`}>{item.count} 期</span>
              </div>
            );
          })}
        </div>
      </div>
    );
  }

  // 注释：渲染单条匹配记录的号码行
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderRecordBalls(record: MatchRecordItem, resultData: MatchHistoryResponse) {
    const frontTone = resolveBallTone(resultData.lotteryType, 'front');
    const backTone = resolveBallTone(resultData.lotteryType, 'back');
    return (
      <div className="flex flex-wrap items-center gap-1.5">
        {record.drawFrontNumbers.map(function renderFront(num) {
          const matched = record.matchedFrontNumbers.includes(num);
          return <NumberBall key={`f-${record.issue}-${num}`} number={num} tone={frontTone} size="sm" matched={matched} dim={!matched} />;
        })}
        <span className="text-gray-600">+</span>
        {record.drawBackNumbers.map(function renderBack(num) {
          const matched = record.matchedBackNumbers.includes(num);
          return <NumberBall key={`b-${record.issue}-${num}`} number={num} tone={backTone} size="sm" matched={matched} dim={!matched} />;
        })}
      </div>
    );
  }

  // 注释：渲染匹配明细表格
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderRecords(resultData: MatchHistoryResponse) {
    return (
      <div className="rounded-2xl bg-[#161a22] border border-[#2a3140] overflow-hidden">
        <div className="px-4 py-3 border-b border-[#2a3140] flex flex-wrap items-center justify-between gap-2">
          <h3 className="text-sm font-semibold text-white">匹配明细（最多展示 200 条，按命中个数降序）</h3>
          <span className="text-xs text-gray-500">共 {resultData.matchedCount} 条</span>
        </div>
        {resultData.records.length === 0 ? (
          <div className="p-6 text-center text-xs text-gray-500">没有满足条件的历史记录</div>
        ) : (
          <div className="divide-y divide-[#202632]">
            {resultData.records.map(function renderRecord(record) {
              return (
                <div key={record.issue} className="px-4 py-3 flex flex-wrap items-center justify-between gap-3 hover:bg-[#1a1f2b]">
                  <div className="min-w-[150px]">
                    <div className="text-xs text-gray-200 font-mono">第 {record.issue} 期</div>
                    <div className="text-[11px] text-gray-500">{record.drawDate || '--'}</div>
                  </div>
                  {renderRecordBalls(record, resultData)}
                  <div className="flex items-center gap-2 text-[11px]">
                    <span className="px-2 py-0.5 rounded bg-[#10141c] border border-[#242b39] text-gray-300">
                      {currentType.frontLabel} {record.matchedFrontCount} + {currentType.backLabel} {record.matchedBackCount}
                    </span>
                    <span className={`px-2 py-0.5 rounded ${record.won ? 'bg-emerald-500/15 text-emerald-300' : 'bg-gray-500/10 text-gray-500'}`}>
                      {record.prizeLevel}
                    </span>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    );
  }

  return (
    <div className="space-y-4 sm:space-y-5">
      {renderTypeBar()}
      <div className="rounded-2xl bg-[#161a22] border border-[#2a3140] p-4 sm:p-5 space-y-4">
        {renderBookImportBar()}
        <NumberPicker
          lotteryType={currentType}
          frontNumbers={frontNumbers}
          backNumbers={backNumbers}
          allowMultiple
          onEnterMultiple={function handleEnterMultiple() {
            showToast('当前查询的是复式号码，将按复式投注进行历史匹配', 'info');
          }}
          onChange={function handleChange(nextFront, nextBack) {
            setFrontNumbers(nextFront);
            setBackNumbers(nextBack);
            setResult(null);
          }}
        />
        {renderOptions()}
      </div>
      {result && (
        <>
          {renderSummary(result)}
          {renderDistribution(result)}
          {renderRecords(result)}
        </>
      )}
      <NumberBookPickerModal
        open={pickerOpen}
        lotteryType={currentType}
        onClose={function handleClosePicker() {
          setPickerOpen(false);
        }}
        onSelect={handleImportFromBook}
      />
    </div>
  );
}
