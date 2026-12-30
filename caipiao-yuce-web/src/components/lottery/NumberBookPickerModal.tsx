'use client';

import React, { useEffect, useState } from 'react';
import { BookOpen, Check, Loader2, X } from 'lucide-react';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import { useToast } from '@/components/common/ToastProvider';
import type { LotteryTypeMeta } from '@/lib/modules/lottery/models/response/lotteryType.response';
import type { UserNumberItem } from '@/lib/modules/number/models/response/userNumber.response';
import { NumberBall, resolveBallTone } from './NumberBall';

interface NumberBookPickerModalProps {
  open: boolean;
  lotteryType: LotteryTypeMeta;
  onClose: () => void;
  onSelect: (item: UserNumberItem) => void;
}

const PICKER_PAGE_SIZE = 10;

// 注释：从号码簿选择号码的弹窗组件
// 时间：2026/12/30 16:00
// 作者：郭翰林
export function NumberBookPickerModal({ open, lotteryType, onClose, onSelect }: NumberBookPickerModalProps) {
  const { showToast } = useToast();
  const [list, setList] = useState<UserNumberItem[]>([]);
  const [page, setPage] = useState<number>(1);
  const [totalPages, setTotalPages] = useState<number>(1);
  const [total, setTotal] = useState<number>(0);
  const [loading, setLoading] = useState<boolean>(false);

  // 注释：加载当前彩种的号码簿数据
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  async function loadList(pageNo: number) {
    setLoading(true);
    try {
      const res = await NetWorkController.listUserNumbers({
        lotteryType: lotteryType.code,
        page: pageNo,
        size: PICKER_PAGE_SIZE,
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

  useEffect(function loadWhenOpen() {
    if (!open) {
      return;
    }
    setPage(1);
    loadList(1);
  }, [open, lotteryType.code]);

  // 注释：选择某一条号码并关闭弹窗
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  function handleChoose(item: UserNumberItem) {
    onSelect(item);
    onClose();
  }

  if (!open) {
    return null;
  }

  // 注释：渲染单条号码簿记录
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  function renderItem(item: UserNumberItem) {
    const frontTone = resolveBallTone(item.lotteryType, 'front');
    const backTone = resolveBallTone(item.lotteryType, 'back');
    return (
      <button
        key={item.id}
        type="button"
        onClick={function handleClick() {
          handleChoose(item);
        }}
        className="w-full text-left rounded-xl bg-[#10141c] border border-[#242b39] hover:border-amber-500/60 px-3 py-3 space-y-2 transition-colors active:scale-[0.99]"
      >
        <div className="flex items-center justify-between gap-2 text-[11px]">
          <div className="flex flex-wrap items-center gap-2 min-w-0">
            <span className="px-2 py-0.5 rounded bg-rose-500/15 text-rose-300 font-medium">{item.lotteryTypeName}</span>
            {item.issue && <span className="text-gray-400 font-mono">第 {item.issue} 期</span>}
            {item.note && <span className="text-gray-500 truncate">备注：{item.note}</span>}
          </div>
          <span className="inline-flex items-center gap-1 text-amber-300 shrink-0">
            <Check className="w-3.5 h-3.5" />
            选择
          </span>
        </div>
        <div className="flex flex-wrap items-center gap-1.5">
          {item.frontNumbers.map(function renderFront(num) {
            return <NumberBall key={`f-${item.id}-${num}`} number={num} tone={frontTone} size="sm" />;
          })}
          <span className="text-gray-600">+</span>
          {item.backNumbers.map(function renderBack(num) {
            return <NumberBall key={`b-${item.id}-${num}`} number={num} tone={backTone} size="sm" />;
          })}
        </div>
      </button>
    );
  }

  // 注释：渲染弹窗底部分页条
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  function renderPagination() {
    if (totalPages <= 1) {
      return null;
    }
    return (
      <div className="flex items-center justify-center gap-3 text-xs pt-1">
        <button
          type="button"
          disabled={page <= 1 || loading}
          onClick={function handlePrev() {
            const nextPage = page - 1;
            setPage(nextPage);
            loadList(nextPage);
          }}
          className="px-4 py-2 rounded-lg bg-[#11151d] border border-[#2a3140] text-gray-300 disabled:opacity-40"
        >
          上一页
        </button>
        <span className="text-gray-400">第 {page} / {totalPages} 页</span>
        <button
          type="button"
          disabled={page >= totalPages || loading}
          onClick={function handleNext() {
            const nextPage = page + 1;
            setPage(nextPage);
            loadList(nextPage);
          }}
          className="px-4 py-2 rounded-lg bg-[#11151d] border border-[#2a3140] text-gray-300 disabled:opacity-40"
        >
          下一页
        </button>
      </div>
    );
  }

  return (
    <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-end sm:items-center justify-center p-0 sm:p-4" onClick={onClose}>
      <div
        className="w-full sm:max-w-lg bg-[#161a22] border border-[#2a3140] rounded-t-2xl sm:rounded-2xl shadow-2xl max-h-[88vh] flex flex-col pb-[env(safe-area-inset-bottom)] sm:pb-0"
        onClick={function stopPropagation(e) {
          e.stopPropagation();
        }}
      >
        <div className="flex items-center justify-between gap-3 px-4 py-3 border-b border-[#2a3140] shrink-0">
          <div className="flex items-center gap-2 min-w-0">
            <BookOpen className="w-4 h-4 text-amber-400 shrink-0" />
            <h3 className="text-sm font-semibold text-white truncate">
              从号码簿选择 · {lotteryType.displayName}
            </h3>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="关闭号码簿选择"
            className="p-1.5 rounded-lg text-gray-400 hover:text-white hover:bg-[#0f131b] shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
        <div className="flex-1 overflow-y-auto p-4 space-y-3">
          <div className="text-[11px] text-gray-500">共 {total} 组 {lotteryType.displayName} 号码，点击即可导入使用</div>
          {loading ? (
            <div className="py-10 flex items-center justify-center gap-2 text-sm text-gray-400">
              <Loader2 className="w-4 h-4 animate-spin" />
              正在加载号码簿...
            </div>
          ) : list.length === 0 ? (
            <div className="py-10 text-center space-y-2">
              <BookOpen className="w-6 h-6 text-gray-500 mx-auto" />
              <p className="text-sm text-gray-400">暂无 {lotteryType.displayName} 号码</p>
              <p className="text-xs text-gray-500">可先在中奖查询或号码簿中保存常用号码</p>
            </div>
          ) : (
            <div className="space-y-2">{list.map(renderItem)}</div>
          )}
          {renderPagination()}
        </div>
      </div>
    </div>
  );
}
