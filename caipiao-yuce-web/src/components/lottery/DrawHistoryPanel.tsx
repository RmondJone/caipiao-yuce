'use client';

import React, { useEffect, useState } from 'react';
import { CalendarDays, Coins, RefreshCw, Sparkles } from 'lucide-react';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import { useToast } from '@/components/common/ToastProvider';
import type { LotteryTypeMeta } from '@/lib/modules/lottery/models/response/lotteryType.response';
import type { LotteryDraw } from '@/lib/modules/lottery/models/response/lotteryDraw.response';
import { NumberBall, resolveBallTone } from './NumberBall';

interface DrawHistoryPanelProps {
  types: LotteryTypeMeta[];
}

const PAGE_SIZE = 20;

// 注释：格式化金额字段，兼容带千分位逗号的原始数据
// 时间：2026/12/30 18:00
// 作者：郭翰林
function formatAmount(raw?: string | null): string {
  if (!raw) {
    return '--';
  }
  const numeric = Number(String(raw).replace(/,/g, '').trim());
  if (Number.isNaN(numeric)) {
    return '--';
  }
  return `${numeric.toLocaleString()} 元`;
}

// 注释：开奖数据查询与同步面板
// 时间：2026/12/30 10:00
// 作者：郭翰林
export function DrawHistoryPanel({ types }: DrawHistoryPanelProps) {
  const { showToast } = useToast();
  const [selectedType, setSelectedType] = useState<string>(types[0]?.code || 'SSQ');
  const [latestDraw, setLatestDraw] = useState<LotteryDraw | null>(null);
  const [drawList, setDrawList] = useState<LotteryDraw[]>([]);
  const [page, setPage] = useState<number>(1);
  const [totalPages, setTotalPages] = useState<number>(1);
  const [total, setTotal] = useState<number>(0);
  const [loading, setLoading] = useState<boolean>(false);
  const [syncing, setSyncing] = useState<boolean>(false);

  const currentType = types.find(function matchType(item) {
    return item.code === selectedType;
  }) || types[0];

  // 注释：加载最新开奖与分页列表
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  async function loadDraws(typeCode: string, pageNo: number) {
    setLoading(true);
    try {
      const [latestRes, pageRes] = await Promise.all([
        NetWorkController.getLatestDraw(typeCode).catch(function catchLatest() {
          return null;
        }),
        NetWorkController.getDrawPage({ lotteryType: typeCode, page: pageNo, size: PAGE_SIZE }),
      ]);
      setLatestDraw(latestRes && latestRes.code === 200 ? (latestRes.data || null) : null);
      if (pageRes?.code === 200 && pageRes.data) {
        setDrawList(pageRes.data.list || []);
        setTotalPages(Math.max(1, pageRes.data.pages || 1));
        setTotal(pageRes.data.total || 0);
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '加载开奖数据失败', 'error');
    } finally {
      setLoading(false);
    }
  }

  useEffect(function loadOnMount() {
    loadDraws(selectedType, page);
  }, [selectedType, page]);

  // 注释：手动触发在线同步
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  async function handleSync() {
    setSyncing(true);
    try {
      const res = await NetWorkController.syncLottery({ lotteryType: selectedType, pages: 2 });
      if (res?.code === 200 && res.data) {
        const item = res.data.results[0];
        if (item?.success) {
          showToast(item.message || '同步完成', 'success');
        } else {
          showToast(item?.message || '同步失败', 'error');
        }
        await loadDraws(selectedType, 1);
        setPage(1);
      } else {
        showToast(res?.message || '同步失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '同步请求失败', 'error');
    } finally {
      setSyncing(false);
    }
  }

  // 注释：渲染彩种切换与同步按钮
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderToolbar() {
    return (
      <div className="flex flex-col sm:flex-row sm:flex-wrap sm:items-center sm:justify-between gap-3">
        <div className="grid grid-cols-2 sm:flex sm:items-center gap-2">
          {types.map(function renderTypeButton(item) {
            const active = item.code === selectedType;
            return (
              <button
                key={item.code}
                type="button"
                onClick={function handleSelectType() {
                  setSelectedType(item.code);
                  setPage(1);
                }}
                className={`px-4 py-2 rounded-lg text-sm font-medium border transition-all active:scale-[0.98] ${
                  active
                    ? 'bg-rose-600/20 border-rose-500 text-rose-200'
                    : 'bg-[#161a22] border-[#2a3140] text-gray-400 hover:text-white'
                }`}
              >
                {item.displayName}
              </button>
            );
          })}
        </div>
        <button
          type="button"
          onClick={handleSync}
          disabled={syncing}
          className="inline-flex items-center justify-center gap-2 px-4 py-2.5 sm:py-2 rounded-lg text-sm font-medium bg-gradient-to-r from-rose-600 to-amber-500 text-white hover:opacity-90 disabled:opacity-50 active:scale-[0.99]"
        >
          <RefreshCw className={`w-4 h-4 ${syncing ? 'animate-spin' : ''}`} />
          {syncing ? '正在同步最新开奖...' : '同步最新开奖'}
        </button>
      </div>
    );
  }

  // 注释：渲染最新一期开奖主卡片
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderLatestCard() {
    if (!latestDraw) {
      return (
        <div className="p-8 rounded-2xl bg-[#161a22] border border-dashed border-[#2a3140] text-center space-y-2">
          <Sparkles className="w-6 h-6 text-amber-400 mx-auto" />
          <p className="text-sm text-gray-300">暂无 {currentType?.displayName} 开奖数据</p>
          <p className="text-xs text-gray-500">点击右上角「同步最新开奖」按钮，自动从官方公开数据源抓取历史与当期开奖。</p>
        </div>
      );
    }
    const frontTone = resolveBallTone(latestDraw.lotteryType, 'front');
    const backTone = resolveBallTone(latestDraw.lotteryType, 'back');
    const firstPrize = latestDraw.prizeDetail?.find(function findFirst(item) {
      return item.level.indexOf('一等奖') >= 0 && item.level.indexOf('追加') < 0;
    });
    return (
      <div className="rounded-2xl bg-gradient-to-br from-[#1d1826] via-[#161a22] to-[#161a22] border border-amber-500/30 p-4 sm:p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <span className="px-2 py-0.5 rounded-md bg-amber-500/15 text-amber-300 text-[11px] font-medium">最新开奖</span>
            <h2 className="text-lg font-bold text-white">
              {latestDraw.lotteryTypeName} 第 {latestDraw.issue} 期
            </h2>
          </div>
          <span className="inline-flex items-center gap-1.5 text-xs text-gray-400">
            <CalendarDays className="w-3.5 h-3.5" />
            {latestDraw.drawDate || '--'}
          </span>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          {latestDraw.frontNumbers.map(function renderFront(num) {
            return <NumberBall key={`lf-${num}`} number={num} tone={frontTone} size="lg" />;
          })}
          <span className="text-gray-600 mx-1">+</span>
          {latestDraw.backNumbers.map(function renderBack(num) {
            return <NumberBall key={`lb-${num}`} number={num} tone={backTone} size="lg" />;
          })}
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs">
          {renderStatBox('本期销售额', formatAmount(latestDraw.sales))}
          {renderStatBox('奖池滚存', formatAmount(latestDraw.poolMoney))}
          {renderStatBox('一等奖', firstPrize ? `${firstPrize.count || 0} 注 / 单注 ${Number(firstPrize.amount || 0).toLocaleString()} 元` : '--')}
        </div>
      </div>
    );
  }

  // 注释：渲染开奖统计小卡片
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderStatBox(label: string, value: string) {
    return (
      <div className="rounded-xl bg-[#0f131b] border border-[#242b39] px-3 py-2.5">
        <div className="text-gray-500 mb-1">{label}</div>
        <div className="text-gray-100 font-medium flex items-center gap-1.5">
          <Coins className="w-3.5 h-3.5 text-amber-400" />
          {value}
        </div>
      </div>
    );
  }

  // 注释：渲染单期开奖号码球行
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  function renderDrawBalls(draw: LotteryDraw, size: 'sm' | 'md' = 'sm') {
    const frontTone = resolveBallTone(draw.lotteryType, 'front');
    const backTone = resolveBallTone(draw.lotteryType, 'back');
    return (
      <div className="flex flex-wrap items-center gap-1.5">
        {draw.frontNumbers.map(function renderFront(num) {
          return <NumberBall key={`f-${draw.issue}-${num}`} number={num} tone={frontTone} size={size} />;
        })}
        <span className="text-gray-600">+</span>
        {draw.backNumbers.map(function renderBack(num) {
          return <NumberBall key={`b-${draw.issue}-${num}`} number={num} tone={backTone} size={size} />;
        })}
      </div>
    );
  }

  // 注释：渲染历史开奖表格
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderHistoryTable() {
    return (
      <div className="rounded-2xl bg-[#161a22] border border-[#2a3140] overflow-hidden">
        <div className="px-4 py-3 border-b border-[#2a3140] flex items-center justify-between">
          <h3 className="text-sm font-semibold text-white">历史开奖记录</h3>
          <span className="text-xs text-gray-500">共 {total} 期</span>
        </div>
        {loading ? (
          <div className="p-8 text-center text-sm text-gray-400">正在加载...</div>
        ) : drawList.length === 0 ? (
          <div className="p-8 text-center text-sm text-gray-500">暂无历史开奖记录，请先同步数据</div>
        ) : (
          <>
            {renderMobileCardList()}
            <div className="hidden sm:block overflow-x-auto">
              <table className="w-full text-xs">
                <thead>
                  <tr className="text-gray-500 border-b border-[#2a3140] bg-[#11151d]">
                    <th className="text-left px-4 py-3 font-medium">期号</th>
                    <th className="text-left px-4 py-3 font-medium">开奖日期</th>
                    <th className="text-left px-4 py-3 font-medium">开奖号码</th>
                  </tr>
                </thead>
                <tbody>
                  {drawList.map(function renderRow(draw) {
                    return (
                      <tr key={`${draw.lotteryType}-${draw.issue}`} className="border-b border-[#202632] last:border-0 hover:bg-[#1a1f2b]">
                        <td className="px-4 py-3 font-mono text-gray-200 whitespace-nowrap">{draw.issue}</td>
                        <td className="px-4 py-3 text-gray-400 whitespace-nowrap">{draw.drawDate || '--'}</td>
                        <td className="px-4 py-3">{renderDrawBalls(draw, 'sm')}</td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </>
        )}
        {renderPagination()}
      </div>
    );
  }

  // 注释：渲染移动端历史开奖卡片列表
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  function renderMobileCardList() {
    return (
      <div className="sm:hidden divide-y divide-[#202632]">
        {drawList.map(function renderCard(draw) {
          return (
            <div key={`m-${draw.lotteryType}-${draw.issue}`} className="px-3 py-3 space-y-2">
              <div className="flex items-center justify-between gap-2 text-xs">
                <span className="font-mono text-gray-200">第 {draw.issue} 期</span>
                <span className="text-gray-500">{draw.drawDate || '--'}</span>
              </div>
              {renderDrawBalls(draw, 'sm')}
            </div>
          );
        })}
      </div>
    );
  }

  // 注释：渲染分页控制条
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderPagination() {
    if (totalPages <= 1) {
      return null;
    }
    return (
      <div className="px-4 py-3 border-t border-[#2a3140] flex items-center justify-center gap-3 text-xs">
        <button
          type="button"
          disabled={page <= 1}
          onClick={function handlePrev() {
            setPage(page - 1);
          }}
          className="px-4 py-2 rounded-lg bg-[#11151d] border border-[#2a3140] text-gray-300 disabled:opacity-40"
        >
          上一页
        </button>
        <span className="text-gray-400">
          第 {page} / {totalPages} 页
        </span>
        <button
          type="button"
          disabled={page >= totalPages}
          onClick={function handleNext() {
            setPage(page + 1);
          }}
          className="px-4 py-2 rounded-lg bg-[#11151d] border border-[#2a3140] text-gray-300 disabled:opacity-40"
        >
          下一页
        </button>
      </div>
    );
  }

  return (
    <div className="space-y-5">
      {renderToolbar()}
      {renderLatestCard()}
      {renderHistoryTable()}
    </div>
  );
}
