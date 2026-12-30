'use client';

import React from 'react';
import type { LotteryTypeMeta } from '@/lib/modules/lottery/models/response/lotteryType.response';
import { NumberBall, resolveBallTone, type BallTone } from './NumberBall';

interface NumberPickerProps {
  lotteryType: LotteryTypeMeta;
  frontNumbers: number[];
  backNumbers: number[];
  onChange: (frontNumbers: number[], backNumbers: number[]) => void;
  disabled?: boolean;
  allowMultiple?: boolean;
  onEnterMultiple?: (frontNumbers: number[], backNumbers: number[]) => void;
}

// 注释：双区号码选择器组件 (支持双色球/大乐透)
// 时间：2026/12/30 10:00
// 作者：郭翰林
export function NumberPicker({
  lotteryType,
  frontNumbers,
  backNumbers,
  onChange,
  disabled = false,
  allowMultiple = false,
  onEnterMultiple,
}: NumberPickerProps) {
  const frontTone = resolveBallTone(lotteryType.code, 'front');
  const backTone = resolveBallTone(lotteryType.code, 'back');
  const isMultiple = isMultipleSelection(frontNumbers, backNumbers);

  // 注释：判断当前选择是否为复式号码
  // 时间：2026/12/30 18:30
  // 作者：郭翰林
  function isMultipleSelection(front: number[], back: number[]): boolean {
    return front.length > lotteryType.frontCount || back.length > lotteryType.backCount;
  }

  // 注释：切换某个号码的选中状态
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function handleToggle(area: 'front' | 'back', num: number) {
    if (disabled) {
      return;
    }
    let nextFront = frontNumbers;
    let nextBack = backNumbers;
    if (area === 'front') {
      nextFront = toggleNumber(frontNumbers, num, lotteryType.frontCount);
    } else {
      nextBack = toggleNumber(backNumbers, num, lotteryType.backCount);
    }
    onChange(nextFront, nextBack);
    if (onEnterMultiple && isMultipleSelection(nextFront, nextBack) && !isMultiple) {
      onEnterMultiple(nextFront, nextBack);
    }
  }

  // 注释：按数量上限切换号码
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function toggleNumber(selected: number[], num: number, maxCount: number): number[] {
    if (selected.includes(num)) {
      return selected.filter(function removeCurrent(item) {
        return item !== num;
      });
    }
    if (!allowMultiple && selected.length >= maxCount) {
      return selected;
    }
    return [...selected, num].sort(function ascending(a, b) {
      return a - b;
    });
  }

  // 注释：格式化已选数量提示
  // 时间：2026/12/30 18:30
  // 作者：郭翰林
  function formatSelectedCount(selected: number[], count: number): string {
    if (!allowMultiple) {
      return `已选 ${selected.length}/${count}`;
    }
    return `已选 ${selected.length}/${count}${selected.length > count ? ' 复式' : ''}`;
  }

  // 注释：渲染单个区域的号码网格
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderGrid(area: 'front' | 'back', max: number, selected: number[], tone: BallTone, label: string, count: number) {
    const numbers = Array.from({ length: max }, function build(_, index) {
      return index + 1;
    });
    return (
      <div className="space-y-2">
        <div className="flex items-center justify-between text-xs">
          <span className="font-medium text-gray-300">{label}</span>
          <span className="text-gray-500">
            {formatSelectedCount(selected, count)}
          </span>
        </div>
        <div className="grid grid-cols-7 sm:grid-cols-9 md:grid-cols-12 gap-1.5 sm:gap-2">
          {numbers.map(function renderNumber(num) {
            const isSelected = selected.includes(num);
            return (
              <button
                key={num}
                type="button"
                disabled={disabled}
                onClick={function handleClick() {
                  handleToggle(area, num);
                }}
                className={`h-10 sm:h-9 rounded-lg text-sm sm:text-xs font-mono font-semibold border transition-all active:scale-95 ${
                  isSelected
                    ? `${tone === 'red' ? 'bg-rose-600 border-rose-400 text-white' : tone === 'blue' ? 'bg-blue-600 border-blue-400 text-white' : tone === 'gold' ? 'bg-amber-500 border-amber-300 text-[#2a1700]' : 'bg-violet-600 border-violet-400 text-white'}`
                    : 'bg-[#11151d] border-[#2a3140] text-gray-400 hover:border-gray-500 hover:text-gray-200'
                } disabled:opacity-50`}
              >
                {String(num).padStart(2, '0')}
              </button>
            );
          })}
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-4">
      {allowMultiple && (
        <div className="text-[11px] text-gray-500">
          支持复式投注：{lotteryType.frontLabel}可多选（至少 {lotteryType.frontCount} 个），{lotteryType.backLabel}可多选（至少 {lotteryType.backCount} 个）
        </div>
      )}
      {renderGrid('front', lotteryType.frontMax, frontNumbers, frontTone, lotteryType.frontLabel, lotteryType.frontCount)}
      {renderGrid('back', lotteryType.backMax, backNumbers, backTone, lotteryType.backLabel, lotteryType.backCount)}
      {isMultiple && (
        <div className="rounded-lg bg-amber-500/10 border border-amber-500/30 px-3 py-2 text-xs text-amber-200">
          当前选择的是复式号码
        </div>
      )}
      <div className="flex items-center gap-2 text-xs text-gray-500">
        <span>已选号码：</span>
        {frontNumbers.length === 0 && backNumbers.length === 0 && <span>尚未选择</span>}
        <div className="flex flex-wrap items-center gap-1">
          {frontNumbers.map(function renderFront(num) {
            return <NumberBall key={`f-${num}`} number={num} tone={frontTone} size="sm" />;
          })}
          {backNumbers.map(function renderBack(num) {
            return <NumberBall key={`b-${num}`} number={num} tone={backTone} size="sm" />;
          })}
        </div>
      </div>
    </div>
  );
}
