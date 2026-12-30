import React from 'react';

export type BallTone = 'red' | 'blue' | 'gold' | 'violet' | 'slate' | 'green';

interface NumberBallProps {
  number: number;
  tone: BallTone;
  size?: 'sm' | 'md' | 'lg';
  matched?: boolean;
  dim?: boolean;
}

const TONE_CLASSES: Record<BallTone, string> = {
  red: 'bg-gradient-to-br from-rose-500 to-red-700 border-rose-300/50 text-white',
  blue: 'bg-gradient-to-br from-sky-500 to-blue-700 border-sky-300/50 text-white',
  gold: 'bg-gradient-to-br from-amber-400 to-orange-600 border-amber-200/60 text-[#2a1700]',
  violet: 'bg-gradient-to-br from-violet-500 to-purple-700 border-violet-300/50 text-white',
  slate: 'bg-[#222838] border-[#3a4359] text-gray-200',
  green: 'bg-gradient-to-br from-emerald-500 to-green-700 border-emerald-300/50 text-white',
};

const SIZE_CLASSES = {
  sm: 'w-7 h-7 text-xs',
  md: 'w-9 h-9 text-sm',
  lg: 'w-11 h-11 text-base',
};

// 注释：彩票号码球展示组件
// 时间：2026/12/30 10:00
// 作者：郭翰林
export function NumberBall({ number, tone, size = 'md', matched = false, dim = false }: NumberBallProps) {
  const sizeClass = SIZE_CLASSES[size];
  const stateClass = matched
    ? 'ring-2 ring-amber-300 ring-offset-2 ring-offset-[#161a22] scale-105'
    : (dim ? 'opacity-45' : '');

  return (
    <span
      className={`inline-flex items-center justify-center rounded-full border font-bold font-mono select-none ${sizeClass} ${TONE_CLASSES[tone]} ${stateClass}`}
    >
      {String(number).padStart(2, '0')}
    </span>
  );
}

// 注释：根据彩种与区域返回号码球色调
// 时间：2026/12/30 10:00
// 作者：郭翰林
export function resolveBallTone(lotteryType: string, area: 'front' | 'back'): BallTone {
  if (lotteryType === 'DLT') {
    return area === 'front' ? 'gold' : 'violet';
  }
  return area === 'front' ? 'red' : 'blue';
}
