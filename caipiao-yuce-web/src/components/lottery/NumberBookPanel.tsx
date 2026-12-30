'use client';

import React, { useEffect, useState } from 'react';
import { BookOpen, Loader2, SearchCheck, Trash2 } from 'lucide-react';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import { useToast } from '@/components/common/ToastProvider';
import type { LotteryTypeMeta } from '@/lib/modules/lottery/models/response/lotteryType.response';
import type { UserNumberItem } from '@/lib/modules/number/models/response/userNumber.response';
import type { PrizeCheckResponse } from '@/lib/modules/prize/models/response/prizeCheck.response';
import { NumberBall, resolveBallTone } from './NumberBall';

interface NumberBookPanelProps {
  types: LotteryTypeMeta[];
}

const PAGE_SIZE = 8;

// 注释：用户号码簿面板
// 时间：2026/12/30 10:00
export function NumberBookPanel({ types }: NumberBookPanelProps) {
  const { showToast } = useToast();
  const [filterType, setFilterType] = useState<string>('');
  const [list, setList] = useState<UserNumberItem[]>([]);
  const [page, setPage] = useState<number>(1);
  const [totalPages, setTotalPages] = useState<number>(1);
  const [total, setTotal] = useState<number>(0);
  const [loading, setLoading] = useState<boolean>(false);
  const [checkingId, setCheckingId] = useState<number | null>(null);
  const [checkResults, setCheckResults] = useState<Record<number, PrizeCheckResponse>>({});

  // 注释：加载号码簿分页列表
  // 时间：2026/12/30 10:00
  async function loadList(typeCode: string, pageNo: number) {
    setLoading(true);
    try {
      const res = await NetWorkController.listUserNumbers({
        lotteryType: typeCode || undefined,
        page: pageNo,
        size: PAGE_SIZE,
      });
      if (res?.code === 200 && res.data) {
        setList(res.data.list || []);
        setTotal(res.data.total || 0);
        setTotalPages(Math.max(1, res.data.pages || 1));
      } else {
        showToast(res?.message || '加载号码簿失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '加载号码簿失败', 'error');
    } finally {
      setLoading(false);
    }
  }

  useEffect(function loadOnChange() {
    loadList(filterType, page);
  }, [filterType, page]);

  // 注释：删除号码簿记录
  // 时间：2026/12/30 10:00
  async function handleDelete(id: number) {
    try {
      const res = await NetWorkController.deleteUserNumber({ id });
      if (res?.code === 200) {
        showToast('已删除', 'success');
        await loadList(filterType, page);
      } else {
        showToast(res?.message || '删除失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '删除请求失败', 'error');
    }
  }

  // 注释：对号码簿条目执行中奖查询
  // 时间：2026/12/30 10:00
  async function handleCheckRow(item: UserNumberItem) {
    setCheckingId(item.id);
    try {
      const res = await NetWorkController.checkPrize({
        lotteryType: item.lotteryType,
        issue: item.issue || undefined,
        frontNumbers: item.frontNumbers,
        backNumbers: item.backNumbers,
      });
      if (res?.code === 200 && res.data) {
        setCheckResults(function updateResult(prev) {
          return { ...prev, [item.id]: res.data as PrizeCheckResponse };
        });
      } else {
        showToast(res?.message || '查询失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '查询请求失败', 'error');
    } finally {
      setCheckingId(null);
    }
  }

  // 注释：渲染筛选栏
  // 时间：2026/12/30 10:00
  function renderFilterBar() {
    return (
      <div className="flex flex-col sm:flex-row sm:flex-wrap sm:items-center sm:justify-between gap-2 sm:gap-3">
        <div className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-0.5 -mx-0.5 px-0.5">
          <button
            type="button"
            onClick={function handleAll() {
              setFilterType('');
              setPage(1);
            }}
            className={`px-4 py-2 rounded-lg text-xs font-medium border shrink-0 ${
              filterType === '' ? 'bg-rose-600/20 border-rose-500 text-rose-200' : 'bg-[#161a22] border-[#2a3140] text-gray-400'
            }`}
          >
            全部
          </button>
          {types.map(function renderType(item) {
            const active = filterType === item.code;
            return (
              <button
                key={item.code}
                type="button"
                onClick={function handleSelect() {
                  setFilterType(item.code);
                  setPage(1);
                }}
                className={`px-4 py-2 rounded-lg text-xs font-medium border shrink-0 ${
                  active ? 'bg-rose-600/20 border-rose-500 text-rose-200' : 'bg-[#161a22] border-[#2a3140] text-gray-400'
                }`}
              >
                {item.displayName}
              </button>
            );
          })}
        </div>
        <span className="text-xs text-gray-500 shrink-0">共 {total} 组号码</span>
      </div>
    );
  }

  // 注释：渲染号码球一行
  // 时间：2026/12/30 10:00
  function renderBalls(item: UserNumberItem) {
    const frontTone = resolveBallTone(item.lotteryType, 'front');
    const backTone = resolveBallTone(item.lotteryType, 'back');
    return (
      <div className="flex flex-wrap items-center gap-1.5">
        {item.frontNumbers.map(function renderFront(num) {
          return <NumberBall key={`f-${item.id}-${num}`} number={num} tone={frontTone} size="sm" />;
        })}
        <span className="text-gray-600">+</span>
        {item.backNumbers.map(function renderBack(num) {
          return <NumberBall key={`b-${item.id}-${num}`} number={num} tone={backTone} size="sm" />;
        })}
      </div>
    );
  }

  // 注释：渲染号码簿自动中奖核验状态
  // 时间：2026/12/31 00:45
  function renderWinStatus(item: UserNumberItem) {
    if (!item.lastCheckedIssue) {
      return null;
    }
    const won = Boolean(item.won);
    return (
      <div className={`text-xs px-3 py-2 rounded-lg border ${won ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-300' : 'bg-[#10141c] border-[#242b39] text-gray-400'}`}>
        <span>
          第 {item.lastCheckedIssue} 期：{won ? `中得 ${item.prizeLevel || '奖项'}` : '未中奖'}
        </span>
        {item.winCheckedTime && (
          <span className="ml-2 text-gray-500">核验于 {item.winCheckedTime}</span>
        )}
      </div>
    );
  }

  // 注释：渲染单条号码卡片
  // 时间：2026/12/30 10:00
  function renderItemCard(item: UserNumberItem) {
    const checkResult = checkResults[item.id];
    return (
      <div
        key={item.id}
        className={`rounded-2xl bg-[#161a22] border p-3 sm:p-4 space-y-3 ${
          item.won ? 'border-emerald-500/40' : 'border-[#2a3140]'
        }`}
      >
        <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
          <div className="flex flex-wrap items-center gap-2">
            <span className="px-2 py-0.5 rounded bg-rose-500/15 text-rose-300 font-medium">{item.lotteryTypeName}</span>
            {item.issue && <span className="text-gray-400 font-mono">第 {item.issue} 期</span>}
            {item.note && <span className="text-gray-500">备注：{item.note}</span>}
            {item.won && (
              <span className="px-2 py-0.5 rounded bg-emerald-500/15 text-emerald-300 font-medium">
                🎉 中奖 · {item.prizeLevel || '已中奖'}
              </span>
            )}
          </div>
          <span className="text-gray-600">{item.createTime || ''}</span>
        </div>
        {renderBalls(item)}
        {renderWinStatus(item)}
        {checkResult && (
          <div className={`text-xs px-3 py-2 rounded-lg border ${checkResult.won ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-300' : 'bg-[#10141c] border-[#242b39] text-gray-400'}`}>
            {checkResult.lotteryTypeName} 第 {checkResult.issue} 期：{checkResult.won ? `中得 ${checkResult.prizeLevel}` : '未中奖'}（命中 {checkResult.matchedFrontCount}+{checkResult.matchedBackCount}）
          </div>
        )}
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={function handleCheck() {
              handleCheckRow(item);
            }}
            disabled={checkingId === item.id}
            className="inline-flex items-center justify-center gap-1.5 px-3 py-2 sm:py-1.5 rounded-lg text-xs bg-[#0f131b] border border-[#2a3140] text-gray-200 hover:border-amber-500/60 hover:text-amber-200 disabled:opacity-50 active:scale-[0.98]"
          >
            {checkingId === item.id ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <SearchCheck className="w-3.5 h-3.5" />}
            查询中奖
          </button>
          <button
            type="button"
            onClick={function handleDeleteClick() {
              handleDelete(item.id);
            }}
            className="inline-flex items-center justify-center gap-1.5 px-3 py-2 sm:py-1.5 rounded-lg text-xs bg-[#0f131b] border border-[#2a3140] text-gray-400 hover:border-rose-500/60 hover:text-rose-300 active:scale-[0.98]"
          >
            <Trash2 className="w-3.5 h-3.5" />
            删除
          </button>
        </div>
      </div>
    );
  }

  // 注释：渲染分页条
  // 时间：2026/12/30 10:00
  function renderPagination() {
    if (totalPages <= 1) {
      return null;
    }
    return (
      <div className="flex items-center justify-center gap-3 text-xs">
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
        <span className="text-gray-400">第 {page} / {totalPages} 页</span>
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
      {renderFilterBar()}
      {loading ? (
        <div className="p-10 text-center text-sm text-gray-400">正在加载号码簿...</div>
      ) : list.length === 0 ? (
        <div className="p-10 rounded-2xl bg-[#161a22] border border-dashed border-[#2a3140] text-center space-y-2">
          <BookOpen className="w-6 h-6 text-gray-500 mx-auto" />
          <p className="text-sm text-gray-400">号码簿还是空的</p>
          <p className="text-xs text-gray-500">在「中奖查询」选好号码后点击「保存到号码簿」即可在此管理。</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
          {list.map(renderItemCard)}
        </div>
      )}
      {renderPagination()}
    </div>
  );
}
