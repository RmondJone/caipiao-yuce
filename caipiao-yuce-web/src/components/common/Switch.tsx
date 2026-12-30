'use client';

import React from 'react';

interface SwitchProps {
  checked: boolean;
  disabled?: boolean;
  ariaLabel?: string;
  onChange: (checked: boolean) => void;
}

// 注释：通用 Switch 切换开关组件
// 时间：2026/12/30 18:00
// 作者：郭翰林
export function Switch({ checked, disabled = false, ariaLabel, onChange }: SwitchProps) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      aria-label={ariaLabel}
      disabled={disabled}
      onClick={function handleToggle() {
        onChange(!checked);
      }}
      className={`relative inline-flex h-6 w-11 shrink-0 items-center rounded-full border transition-colors duration-200 disabled:opacity-50 ${
        checked ? 'bg-rose-600 border-rose-400' : 'bg-[#2a3140] border-[#3a4354]'
      }`}
    >
      <span
        className={`pointer-events-none inline-block h-5 w-5 transform rounded-full bg-white shadow transition-transform duration-200 ${
          checked ? 'translate-x-5' : 'translate-x-0.5'
        }`}
      />
    </button>
  );
}
