'use client';

import React, { useEffect } from 'react';
import { X } from 'lucide-react';
import type { PredictionRecordItem } from '@/lib/modules/prediction/models/response/predictionHistory.response';
import { PredictionHistoryDetail } from './PredictionHistoryDetail';

interface PredictionHistoryModalProps {
  item: PredictionRecordItem | null;
  onClose: () => void;
}

// 注释：预测历史详情弹窗组件
// 时间：2026/12/30 18:30
export function PredictionHistoryModal({ item, onClose }: PredictionHistoryModalProps) {
  useEffect(function handleEscapeKey() {
    if (!item) {
      return undefined;
    }
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        onClose();
      }
    }
    window.addEventListener('keydown', handleKeyDown);
    return function cleanupListener() {
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [item, onClose]);

  if (!item) {
    return null;
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-3 sm:p-4"
      onClick={function handleBackdropClick() {
        onClose();
      }}
    >
      <div
        className="w-full max-w-5xl max-h-[90vh] flex flex-col rounded-2xl bg-[#12161f] border border-[#2a3140] overflow-hidden"
        onClick={function stopPropagation(e) {
          e.stopPropagation();
        }}
      >
        <div className="flex flex-wrap items-center justify-between gap-2 px-4 py-3 border-b border-[#2a3140] shrink-0">
          <div className="space-y-0.5">
            <h3 className="text-sm font-bold text-white">预测记录详情</h3>
            <p className="text-[11px] text-gray-500">
              {item.lotteryTypeName} · 第 {item.targetIssue || '--'} 期 · {item.createTime || '--'}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="关闭"
            className="inline-flex items-center justify-center w-7 h-7 rounded-md bg-[#0f131b] border border-[#2a3140] text-gray-400 hover:text-white hover:border-rose-500/60"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
        <div className="p-3 overflow-y-auto">
          <PredictionHistoryDetail item={item} />
        </div>
      </div>
    </div>
  );
}
