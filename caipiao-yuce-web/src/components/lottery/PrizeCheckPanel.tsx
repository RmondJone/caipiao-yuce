'use client';

import React, { useState } from 'react';
import { BookmarkPlus, CheckCircle2, Loader2, ScanLine, SearchCheck, XCircle } from 'lucide-react';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import { useToast } from '@/components/common/ToastProvider';
import type { LotteryTypeMeta } from '@/lib/modules/lottery/models/response/lotteryType.response';
import type { PrizeCheckResponse } from '@/lib/modules/prize/models/response/prizeCheck.response';
import { parseTicketQrContent } from '@/lib/modules/prize/ticketQrParser';
import { NumberBall, resolveBallTone } from './NumberBall';
import { NumberPicker } from './NumberPicker';
import { TicketQrScannerModal } from './TicketQrScannerModal';

interface PrizeCheckPayload {
  lotteryType: string;
  typeMeta: LotteryTypeMeta;
  issue?: string;
  frontNumbers: number[];
  backNumbers: number[];
}

interface PrizeCheckPanelProps {
  types: LotteryTypeMeta[];
}

// 注释：中奖查询面板
// 时间：2026/12/30 10:00
// 作者：郭翰林
export function PrizeCheckPanel({ types }: PrizeCheckPanelProps) {
  const { showToast } = useToast();
  const [selectedType, setSelectedType] = useState<string>(types[0]?.code || 'SSQ');
  const [issue, setIssue] = useState<string>('');
  const [frontNumbers, setFrontNumbers] = useState<number[]>([]);
  const [backNumbers, setBackNumbers] = useState<number[]>([]);
  const [checking, setChecking] = useState<boolean>(false);
  const [saving, setSaving] = useState<boolean>(false);
  const [result, setResult] = useState<PrizeCheckResponse | null>(null);
  const [scanOpen, setScanOpen] = useState<boolean>(false);
  const [scanInfo, setScanInfo] = useState<string>('');

  const currentType = types.find(function matchType(item) {
    return item.code === selectedType;
  }) || types[0];

  // 注释：切换彩种并重置已选号码
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function handleSelectType(typeCode: string) {
    setSelectedType(typeCode);
    setFrontNumbers([]);
    setBackNumbers([]);
    setResult(null);
    setScanInfo('');
  }

  // 注释：执行中奖查询请求
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  async function runCheck(payload: PrizeCheckPayload) {
    setChecking(true);
    try {
      const res = await NetWorkController.checkPrize({
        lotteryType: payload.lotteryType,
        issue: payload.issue?.trim() || undefined,
        frontNumbers: payload.frontNumbers,
        backNumbers: payload.backNumbers,
      });
      if (res?.code === 200 && res.data) {
        setResult(res.data);
      } else {
        showToast(res?.message || '查询失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '查询请求失败', 'error');
    } finally {
      setChecking(false);
    }
  }

  // 注释：提交中奖查询
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  async function handleCheck() {
    if (frontNumbers.length < currentType.frontCount || backNumbers.length < currentType.backCount) {
      showToast(`请至少选择 ${currentType.frontCount} 个${currentType.frontLabel}和 ${currentType.backCount} 个${currentType.backLabel}`, 'error');
      return;
    }
    await runCheck({
      lotteryType: selectedType,
      typeMeta: currentType,
      issue,
      frontNumbers,
      backNumbers,
    });
  }

  // 注释：处理扫码识别结果并自动发起中奖查询
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  function handleQrDecode(raw: string): boolean {
    const parsed = parseTicketQrContent(raw, currentType, types);
    if (!parsed) {
      return false;
    }
    const targetType = types.find(function matchType(item) {
      return item.code === parsed.lotteryType;
    }) || currentType;
    setSelectedType(targetType.code);
    setIssue(parsed.issue || '');
    setFrontNumbers(parsed.frontNumbers);
    setBackNumbers(parsed.backNumbers);
    setResult(null);
    setScanOpen(false);
    setScanInfo(`已通过扫码识别 ${targetType.displayName}${parsed.issue ? ` 第 ${parsed.issue} 期` : ''}，正在自动核对中奖...`);
    showToast('扫码识别成功，正在查询是否中奖', 'success');
    runCheck({
      lotteryType: targetType.code,
      typeMeta: targetType,
      issue: parsed.issue,
      frontNumbers: parsed.frontNumbers,
      backNumbers: parsed.backNumbers,
    });
    return true;
  }

  // 注释：将当前号码保存到号码簿
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  async function handleSaveToBook() {
    if (frontNumbers.length < currentType.frontCount || backNumbers.length < currentType.backCount) {
      showToast('请先完整选择号码', 'error');
      return;
    }
    setSaving(true);
    try {
      const res = await NetWorkController.saveUserNumber({
        lotteryType: selectedType,
        issue: issue.trim() || undefined,
        frontNumbers,
        backNumbers,
        note: '中奖查询保存',
      });
      if (res?.code === 200) {
        showToast('已保存到我的号码簿', 'success');
      } else {
        showToast(res?.message || '保存失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '保存请求失败', 'error');
    } finally {
      setSaving(false);
    }
  }

  // 注释：渲染彩种选择条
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

  // 注释：渲染号码球行并按命中高亮
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderDrawBalls(typeCode: string, front: number[], back: number[], matchedFront: number[], matchedBack: number[]) {
    const frontTone = resolveBallTone(typeCode, 'front');
    const backTone = resolveBallTone(typeCode, 'back');
    return (
      <div className="flex flex-wrap items-center gap-1.5">
        {front.map(function renderFront(num) {
          return <NumberBall key={`f-${num}`} number={num} tone={frontTone} size="md" matched={matchedFront.includes(num)} dim={!matchedFront.includes(num)} />;
        })}
        <span className="text-gray-600">+</span>
        {back.map(function renderBack(num) {
          return <NumberBall key={`b-${num}`} number={num} tone={backTone} size="md" matched={matchedBack.includes(num)} dim={!matchedBack.includes(num)} />;
        })}
      </div>
    );
  }

  // 注释：渲染中奖查询结果卡片
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderResultCard() {
    if (!result) {
      return null;
    }
    return (
      <div className={`rounded-2xl border p-4 sm:p-5 space-y-4 ${result.won ? 'bg-emerald-500/5 border-emerald-500/40' : 'bg-[#161a22] border-[#2a3140]'}`}>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            {result.won ? <CheckCircle2 className="w-5 h-5 text-emerald-400" /> : <XCircle className="w-5 h-5 text-gray-500" />}
            <h3 className="text-base font-bold text-white">
              {result.won ? `恭喜！中得 ${result.prizeLevel}` : '很遗憾，本期未中奖'}
            </h3>
          </div>
          <span className="text-xs text-gray-500">
            {result.lotteryTypeName} 第 {result.issue} 期 · {result.drawDate || '--'}
          </span>
        </div>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
          <div className="space-y-2">
            <div className="text-gray-500">开奖号码 (高亮为命中)</div>
            {renderDrawBalls(result.lotteryType, result.drawFrontNumbers, result.drawBackNumbers, result.matchedFrontNumbers, result.matchedBackNumbers)}
          </div>
          <div className="space-y-2">
            <div className="text-gray-500">我的号码</div>
            {renderDrawBalls(result.lotteryType, result.userFrontNumbers, result.userBackNumbers, result.matchedFrontNumbers, result.matchedBackNumbers)}
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-3 text-xs">
          <span className="px-2.5 py-1 rounded-lg bg-[#0f131b] border border-[#2a3140] text-gray-300">
            命中前区 {result.matchedFrontCount} 个 / 后区 {result.matchedBackCount} 个
          </span>
          <span className={`px-2.5 py-1 rounded-lg font-medium ${result.won ? 'bg-emerald-500/15 text-emerald-300' : 'bg-gray-500/15 text-gray-400'}`}>
            {result.prizeLevel}
          </span>
          <span className="text-gray-400">{result.prizeRule}</span>
        </div>
        {result.prizeDetail && result.prizeDetail.length > 0 && renderPrizeDetail()}
      </div>
    );
  }

  // 注释：渲染该期奖级明细
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderPrizeDetail() {
    if (!result) {
      return null;
    }
    return (
      <div className="border-t border-[#2a3140] pt-3 space-y-2">
        <div className="text-xs text-gray-500">本期奖级明细</div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2">
          {result.prizeDetail.map(function renderGrade(grade) {
            return (
              <div key={grade.level} className="rounded-lg bg-[#0f131b] border border-[#242b39] px-3 py-2 text-[11px] flex items-center justify-between gap-2">
                <span className="text-gray-300">{grade.level}</span>
                <span className="text-gray-500">
                  {grade.count || 0} 注 {grade.amount && Number(grade.amount) > 0 ? `/ ${Number(grade.amount).toLocaleString()} 元` : ''}
                </span>
              </div>
            );
          })}
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-4 sm:space-y-5">
      {renderTypeBar()}
      <div className="rounded-2xl bg-[#161a22] border border-[#2a3140] p-4 sm:p-5 space-y-4">
        <div className="flex flex-col sm:flex-row sm:flex-wrap sm:items-end gap-3">
          <div className="w-full sm:w-auto">
            <label className="block text-[11px] text-gray-500 mb-1">期号 (留空则查询最新一期)</label>
            <input
              type="text"
              inputMode="numeric"
              value={issue}
              onChange={function handleIssueChange(e) {
                setIssue(e.target.value.replace(/\D/g, '').slice(0, 7));
              }}
              placeholder="如 2026150"
              className="w-full sm:w-44 bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2.5 sm:py-2 text-base sm:text-sm text-white placeholder-gray-600 focus:outline-none"
            />
          </div>
          <div className="grid grid-cols-1 sm:flex sm:flex-wrap gap-2 w-full sm:w-auto">
            <button
              type="button"
              onClick={function handleOpenScan() {
                setScanOpen(true);
              }}
              className="inline-flex items-center justify-center gap-2 px-5 py-2.5 rounded-lg text-sm font-semibold bg-sky-600 hover:bg-sky-500 text-white active:scale-[0.99]"
            >
              <ScanLine className="w-4 h-4" />
              扫码一键查询
            </button>
            <button
              type="button"
              onClick={handleCheck}
              disabled={checking}
              className="inline-flex items-center justify-center gap-2 px-5 py-2.5 rounded-lg text-sm font-semibold bg-gradient-to-r from-rose-600 to-amber-500 text-white hover:opacity-90 disabled:opacity-50 active:scale-[0.99]"
            >
              {checking ? <Loader2 className="w-4 h-4 animate-spin" /> : <SearchCheck className="w-4 h-4" />}
              {checking ? '正在核对开奖...' : '查询是否中奖'}
            </button>
            <button
              type="button"
              onClick={handleSaveToBook}
              disabled={saving}
              className="inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-lg text-sm font-medium bg-[#0f131b] border border-[#2a3140] text-gray-200 hover:border-amber-500/60 hover:text-amber-200 disabled:opacity-50 active:scale-[0.99]"
            >
              <BookmarkPlus className="w-4 h-4" />
              {saving ? '保存中...' : '保存到号码簿'}
            </button>
          </div>
        </div>
        {scanInfo && (
          <div className="flex items-center justify-between gap-3 rounded-lg bg-sky-500/10 border border-sky-500/30 px-3 py-2 text-xs text-sky-200">
            <span className="min-w-0 break-words">{scanInfo}</span>
            <button
              type="button"
              onClick={function handleClearScanInfo() {
                setScanInfo('');
              }}
              className="text-sky-300/70 hover:text-sky-200 shrink-0"
            >
              知道了
            </button>
          </div>
        )}
        <NumberPicker
          lotteryType={currentType}
          frontNumbers={frontNumbers}
          backNumbers={backNumbers}
          allowMultiple
          onEnterMultiple={function handleEnterMultiple() {
            showToast('当前查询的是复式号码，将按复式投注核对中奖', 'info');
          }}
          onChange={function handleChange(nextFront, nextBack) {
            setFrontNumbers(nextFront);
            setBackNumbers(nextBack);
            setResult(null);
          }}
        />
      </div>
      {renderResultCard()}
      <TicketQrScannerModal
        open={scanOpen}
        title="扫码一键查询中奖"
        hint="将彩票上的二维码对准取景框，识别成功后会自动识别彩种、期号和号码并立即查询是否中奖；桌面端也可从相册选择二维码图片。"
        onClose={function handleCloseScan() {
          setScanOpen(false);
        }}
        onDecode={handleQrDecode}
      />
    </div>
  );
}
