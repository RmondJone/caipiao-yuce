'use client';

import React, { createContext, useContext, useState } from 'react';
import { AlertCircle, CheckCircle2, Info } from 'lucide-react';

type ToastType = 'success' | 'error' | 'info';

interface ToastItem {
  id: number;
  type: ToastType;
  message: string;
}

interface ToastContextValue {
  showToast: (message: string, type?: ToastType) => void;
}

const ToastContext = createContext<ToastContextValue | null>(null);

// 注释：全局轻提示上下文组件
// 时间：2026/12/30 10:00
// 作者：郭翰林
export function ToastProvider({ children }: { children: React.ReactNode }) {
  const [toasts, setToasts] = useState<ToastItem[]>([]);

  // 注释：展示一条自动消失的提示
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function showToast(message: string, type: ToastType = 'info') {
    const id = Date.now() + Math.floor(Math.random() * 10000);
    setToasts(function appendToast(prev) {
      return [...prev, { id, type, message }];
    });
    window.setTimeout(function removeToast() {
      setToasts(function filterToast(prev) {
        return prev.filter(function notCurrent(item) {
          return item.id !== id;
        });
      });
    }, 3800);
  }

  // 注释：渲染单条提示样式
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderToastIcon(type: ToastType) {
    if (type === 'success') {
      return <CheckCircle2 className="w-4 h-4 text-emerald-400" />;
    }
    if (type === 'error') {
      return <AlertCircle className="w-4 h-4 text-rose-400" />;
    }
    return <Info className="w-4 h-4 text-sky-400" />;
  }

  const contextValue: ToastContextValue = { showToast };

  return (
    <ToastContext.Provider value={contextValue}>
      {children}
      <div className="fixed top-3 left-3 right-3 sm:left-auto sm:right-4 sm:top-4 z-[100] flex flex-col gap-2 sm:max-w-sm">
        {toasts.map(function renderToast(toast) {
          return (
            <div
              key={toast.id}
              className="flex items-center gap-2 px-4 py-3 rounded-xl bg-[#161a22] border border-[#2a3140] shadow-2xl text-sm text-gray-100"
            >
              {renderToastIcon(toast.type)}
              <span>{toast.message}</span>
            </div>
          );
        })}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast(): ToastContextValue {
  const ctx = useContext(ToastContext);
  if (!ctx) {
    throw new Error('useToast 必须在 ToastProvider 内部使用');
  }
  return ctx;
}
