'use client';

import React, { useEffect, useRef, useState } from 'react';
import { ChevronDown, Clock } from 'lucide-react';

interface TimeWheelPickerProps {
  value: string;
  onChange: (value: string) => void;
}

const ITEM_HEIGHT = 40;
const VISIBLE_COUNT = 5;
const WHEEL_HEIGHT = ITEM_HEIGHT * VISIBLE_COUNT;
const HOURS = Array.from({ length: 24 }, function buildHour(_, index) {
  return index;
});
const MINUTES = Array.from({ length: 60 }, function buildMinute(_, index) {
  return index;
});

// 注释：数字补零
// 时间：2026/12/30 23:00
function pad2(value: number): string {
  return String(value).padStart(2, '0');
}

// 注释：解析时间小时部分
// 时间：2026/12/30 23:00
function parseHour(value: string): number {
  const [hourText] = (value || '09:00').split(':');
  const hour = Number(hourText);
  if (Number.isNaN(hour)) {
    return 9;
  }
  return Math.max(0, Math.min(23, hour));
}

// 注释：解析时间分钟部分
// 时间：2026/12/30 23:00
function parseMinute(value: string): number {
  const [, minuteText] = (value || '09:00').split(':');
  const minute = Number(minuteText);
  if (Number.isNaN(minute)) {
    return 0;
  }
  return Math.max(0, Math.min(59, minute));
}

// 注释：滚轮时间选择器组件 (HH:mm)
// 时间：2026/12/30 23:00
export function TimeWheelPicker({ value, onChange }: TimeWheelPickerProps) {
  const [open, setOpen] = useState<boolean>(false);
  const [tempHour, setTempHour] = useState<number>(9);
  const [tempMinute, setTempMinute] = useState<number>(0);
  const hourRef = useRef<HTMLDivElement>(null);
  const minuteRef = useRef<HTMLDivElement>(null);

  useEffect(function scrollToSelectedOnOpen() {
    if (!open) {
      return undefined;
    }
    const timer = window.setTimeout(function applyScroll() {
      if (hourRef.current) {
        hourRef.current.scrollTop = tempHour * ITEM_HEIGHT;
      }
      if (minuteRef.current) {
        minuteRef.current.scrollTop = tempMinute * ITEM_HEIGHT;
      }
    }, 0);
    return function cleanupTimer() {
      window.clearTimeout(timer);
    };
  }, [open]);

  // 注释：打开时间选择弹窗
  // 时间：2026/12/30 23:00
  function handleOpen() {
    setTempHour(parseHour(value));
    setTempMinute(parseMinute(value));
    setOpen(true);
  }

  // 注释：关闭时间选择弹窗
  // 时间：2026/12/30 23:00
  function handleClose() {
    setOpen(false);
  }

  // 注释：确认选择的时间
  // 时间：2026/12/30 23:00
  function handleConfirm() {
    onChange(`${pad2(tempHour)}:${pad2(tempMinute)}`);
    setOpen(false);
  }

  // 注释：处理小时滚轮滚动
  // 时间：2026/12/30 23:00
  function handleHourScroll() {
    const el = hourRef.current;
    if (!el) {
      return;
    }
    const index = Math.max(0, Math.min(23, Math.round(el.scrollTop / ITEM_HEIGHT)));
    if (index !== tempHour) {
      setTempHour(index);
    }
  }

  // 注释：处理分钟滚轮滚动
  // 时间：2026/12/30 23:00
  function handleMinuteScroll() {
    const el = minuteRef.current;
    if (!el) {
      return;
    }
    const index = Math.max(0, Math.min(59, Math.round(el.scrollTop / ITEM_HEIGHT)));
    if (index !== tempMinute) {
      setTempMinute(index);
    }
  }

  // 注释：点击小时项定位
  // 时间：2026/12/30 23:00
  function handlePickHour(index: number) {
    setTempHour(index);
    if (hourRef.current) {
      hourRef.current.scrollTo({ top: index * ITEM_HEIGHT, behavior: 'smooth' });
    }
  }

  // 注释：点击分钟项定位
  // 时间：2026/12/30 23:00
  function handlePickMinute(index: number) {
    setTempMinute(index);
    if (minuteRef.current) {
      minuteRef.current.scrollTo({ top: index * ITEM_HEIGHT, behavior: 'smooth' });
    }
  }

  // 注释：渲染单个滚轮列
  // 时间：2026/12/30 23:00
  function renderWheel(
    items: number[],
    selected: number,
    columnRef: React.RefObject<HTMLDivElement>,
    onScroll: () => void,
    onPick: (index: number) => void
  ) {
    const padding = (WHEEL_HEIGHT - ITEM_HEIGHT) / 2;
    return (
      <div className="relative" style={{ height: WHEEL_HEIGHT }}>
        <div
          ref={columnRef}
          onScroll={onScroll}
          className="h-full overflow-y-auto no-scrollbar snap-y snap-mandatory overscroll-contain"
          style={{ paddingTop: padding, paddingBottom: padding }}
        >
          {items.map(function renderItem(item) {
            const active = item === selected;
            return (
              <button
                key={item}
                type="button"
                onClick={function handleClick() {
                  onPick(item);
                }}
                className={`snap-center w-16 flex items-center justify-center text-center transition-colors ${
                  active ? 'text-white font-bold text-lg' : 'text-gray-500 text-sm hover:text-gray-300'
                }`}
                style={{ height: ITEM_HEIGHT }}
              >
                {pad2(item)}
              </button>
            );
          })}
        </div>
        <div className="pointer-events-none absolute inset-x-0 top-0 h-14 bg-gradient-to-b from-[#161a22] to-transparent" />
        <div className="pointer-events-none absolute inset-x-0 bottom-0 h-14 bg-gradient-to-t from-[#161a22] to-transparent" />
      </div>
    );
  }

  // 注释：渲染时间选择弹窗
  // 时间：2026/12/30 23:00
  function renderModal() {
    if (!open) {
      return null;
    }
    return (
      <div
        className="fixed inset-0 z-[80] flex items-center justify-center bg-black/70 px-4"
        onClick={handleClose}
      >
        <div
          className="w-full max-w-xs rounded-2xl bg-[#161a22] border border-[#2a3140] shadow-2xl overflow-hidden"
          onClick={function stopPropagation(e) {
            e.stopPropagation();
          }}
        >
          <div className="px-4 py-3 border-b border-[#242b39] flex items-center justify-between">
            <span className="text-sm font-semibold text-white">选择推送时间</span>
            <span className="text-[11px] text-gray-500">小时 : 分钟</span>
          </div>
          <div className="relative flex items-center justify-center gap-2 py-3">
            <div
              className="pointer-events-none absolute left-1/2 -translate-x-1/2 w-48 rounded-lg bg-rose-500/10 border border-rose-500/40"
              style={{ height: ITEM_HEIGHT, top: (WHEEL_HEIGHT - ITEM_HEIGHT) / 2 + 12 }}
            />
            {renderWheel(HOURS, tempHour, hourRef, handleHourScroll, handlePickHour)}
            <span className="relative z-10 text-lg font-bold text-rose-300">:</span>
            {renderWheel(MINUTES, tempMinute, minuteRef, handleMinuteScroll, handlePickMinute)}
          </div>
          <div className="px-4 py-3 border-t border-[#242b39] flex items-center justify-end gap-2">
            <button
              type="button"
              onClick={handleClose}
              className="px-4 py-2 rounded-lg text-xs text-gray-400 hover:text-white"
            >
              取消
            </button>
            <button
              type="button"
              onClick={handleConfirm}
              className="px-5 py-2 rounded-lg text-xs font-semibold bg-gradient-to-r from-rose-600 to-amber-500 text-white hover:opacity-90 active:scale-[0.98]"
            >
              确定
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div>
      <button
        type="button"
        onClick={handleOpen}
        aria-label="选择推送时间"
        className="w-full flex items-center justify-between gap-2 bg-[#0f131b] border border-[#2a3140] hover:border-rose-500/70 focus:outline-none rounded-lg px-3 py-2 text-sm text-white transition-colors"
      >
        <span className="flex items-center gap-2">
          <Clock className="w-4 h-4 text-gray-400" />
          <span className="font-mono tracking-wide">{value || '09:00'}</span>
        </span>
        <ChevronDown className="w-4 h-4 text-gray-500" />
      </button>
      {renderModal()}
    </div>
  );
}
