'use client';

import React, { useEffect, useState } from 'react';
import { Copy, Check, X } from 'lucide-react';
import type { PredictionRecordItem } from '@/lib/modules/prediction/models/response/predictionHistory.response';

interface LlmTraceModalProps {
  item: PredictionRecordItem;
  onClose: () => void;
}

// 注释：LLM 回溯弹窗组件 (展示发送给大模型的输入与返回输出，支持复制便于回测)
// 时间：2026/12/30 18:30
export function LlmTraceModal({ item, onClose }: LlmTraceModalProps) {
  const [copiedKey, setCopiedKey] = useState<string>('');

  const inputText = item.llmRequestPrompt || item.llmPrompt || '';
  const outputText = item.llmReply || item.llmReasoning || '';

  useEffect(function handleEscapeKey() {
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        onClose();
      }
    }
    window.addEventListener('keydown', handleKeyDown);
    return function cleanupListener() {
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [onClose]);

  // 注释：复制文本到剪贴板并给出短暂反馈
  // 时间：2026/12/30 18:30
  async function handleCopy(key: string, text: string) {
    if (!text) {
      return;
    }
    try {
      if (navigator.clipboard && navigator.clipboard.writeText) {
        await navigator.clipboard.writeText(text);
      } else {
        const textarea = document.createElement('textarea');
        textarea.value = text;
        textarea.style.position = 'fixed';
        textarea.style.opacity = '0';
        document.body.appendChild(textarea);
        textarea.select();
        document.execCommand('copy');
        document.body.removeChild(textarea);
      }
      setCopiedKey(key);
      window.setTimeout(function resetCopied() {
        setCopiedKey(function clear(current) {
          return current === key ? '' : current;
        });
      }, 1500);
    } catch {
      setCopiedKey('');
    }
  }

  // 注释：渲染带复制按钮的文本区块
  // 时间：2026/12/30 18:30
  function renderCopySection(title: string, copyKey: string, text: string, placeholder: string) {
    const copied = copiedKey === copyKey;
    return (
      <section className="space-y-2">
        <div className="flex items-center justify-between gap-2">
          <h4 className="text-xs font-semibold text-sky-300">{title}</h4>
          <button
            type="button"
            disabled={!text}
            onClick={function handleCopyClick() {
              handleCopy(copyKey, text);
            }}
            className="inline-flex items-center gap-1 px-2.5 py-1 rounded-md text-[11px] bg-[#0f131b] border border-[#2a3140] text-gray-300 hover:border-sky-500/60 hover:text-sky-200 disabled:opacity-40 active:scale-[0.98]"
          >
            {copied ? <Check className="w-3 h-3 text-emerald-400" /> : <Copy className="w-3 h-3" />}
            {copied ? '已复制' : '复制'}
          </button>
        </div>
        {text ? (
          <pre className="rounded-lg bg-[#0b0f16] border border-[#242b39] p-3 text-[11px] text-gray-300 leading-relaxed whitespace-pre-wrap break-words max-h-64 overflow-auto font-mono">
            {text}
          </pre>
        ) : (
          <div className="rounded-lg bg-[#0b0f16] border border-[#242b39] p-3 text-[11px] text-gray-500">{placeholder}</div>
        )}
      </section>
    );
  }

  return (
    <div
      className="fixed inset-0 z-[60] flex items-center justify-center bg-black/70 p-3 sm:p-4"
      onClick={function handleBackdropClick() {
        onClose();
      }}
    >
      <div
        className="w-full max-w-4xl max-h-[90vh] overflow-y-auto rounded-2xl bg-[#12161f] border border-sky-500/30 p-4 sm:p-5 space-y-4"
        onClick={function stopPropagation(e) {
          e.stopPropagation();
        }}
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="space-y-0.5">
            <h3 className="text-sm font-bold text-white">LLM 回溯</h3>
            <p className="text-[11px] text-gray-500">
              {item.lotteryTypeName} · 第 {item.targetIssue || '--'} 期 · {item.llmProvider || '--'} / {item.llmModel || '--'}
            </p>
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              disabled={!inputText && !outputText}
              onClick={function handleCopyAll() {
                const allText = `[输入]\n${inputText}\n\n[输出]\n${outputText}`;
                handleCopy('all', allText);
              }}
              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-md text-[11px] bg-[#0f131b] border border-[#2a3140] text-gray-300 hover:border-sky-500/60 hover:text-sky-200 disabled:opacity-40 active:scale-[0.98]"
            >
              {copiedKey === 'all' ? <Check className="w-3 h-3 text-emerald-400" /> : <Copy className="w-3 h-3" />}
              {copiedKey === 'all' ? '已复制' : '复制全部'}
            </button>
            <button
              type="button"
              onClick={onClose}
              aria-label="关闭"
              className="inline-flex items-center justify-center w-7 h-7 rounded-md bg-[#0f131b] border border-[#2a3140] text-gray-400 hover:text-white hover:border-rose-500/60"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>
        {renderCopySection('输入 (发送给大模型的提示词)', 'input', inputText, '该记录未保存发送给大模型的提示词')}
        {renderCopySection('输出 (大模型返回内容)', 'output', outputText, '暂无大模型回复内容')}
        {item.llmError && item.llmError !== '本次未请求大模型融合' && (
          <p className="text-[11px] text-amber-300/90 break-words">错误信息：{item.llmError}</p>
        )}
      </div>
    </div>
  );
}
