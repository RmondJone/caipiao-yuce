'use client';

import React from 'react';
import { BrainCircuit, ListChecks, Sparkles, Target } from 'lucide-react';
import type { PredictionRecordItem } from '@/lib/modules/prediction/models/response/predictionHistory.response';
import type { PredictionCandidate } from '@/lib/modules/prediction/models/response/predictionCommon.response';
import { NumberBall, resolveBallTone } from './NumberBall';

interface PredictionHistoryDetailProps {
  item: PredictionRecordItem;
}

// 注释：预测历史详情展开面板 (推荐结果 + 本地候选命中开奖对比)
// 时间：2026/12/30 20:00
export function PredictionHistoryDetail({ item }: PredictionHistoryDetailProps) {
  // 注释：渲染带命中标记的号码行 (命中的号码高亮、未命中的变暗)
  // 时间：2026/12/30 20:00
  function renderMatchedNumberRow(
    front: number[],
    back: number[],
    matchedFront: number[],
    matchedBack: number[],
    size: 'sm' | 'md' = 'sm'
  ) {
    const frontTone = resolveBallTone(item.lotteryType, 'front');
    const backTone = resolveBallTone(item.lotteryType, 'back');
    const hasDraw = Boolean(item.drawn);
    return (
      <div className="flex flex-wrap items-center gap-1.5">
        {front.map(function renderFront(num) {
          const matched = matchedFront.includes(num);
          return (
            <NumberBall
              key={`f-${num}`}
              number={num}
              tone={frontTone}
              size={size}
              matched={hasDraw && matched}
              dim={hasDraw && !matched}
            />
          );
        })}
        <span className="text-gray-600 mx-0.5">+</span>
        {back.map(function renderBack(num) {
          const matched = matchedBack.includes(num);
          return (
            <NumberBall
              key={`b-${num}`}
              number={num}
              tone={backTone}
              size={size}
              matched={hasDraw && matched}
              dim={hasDraw && !matched}
            />
          );
        })}
      </div>
    );
  }

  // 注释：渲染中奖状态徽标
  // 时间：2026/12/30 20:00
  function renderPrizeBadge(drawn: boolean, won: boolean, prizeLevel?: string | null) {
    if (!drawn) {
      return (
        <span className="px-2 py-0.5 rounded bg-amber-500/10 border border-amber-500/30 text-amber-300 text-[11px]">未开奖</span>
      );
    }
    if (won) {
      return (
        <span className="px-2 py-0.5 rounded bg-emerald-500/15 border border-emerald-500/30 text-emerald-300 text-[11px]">
          已中奖 · {prizeLevel || '中奖'}
        </span>
      );
    }
    return (
      <span className="px-2 py-0.5 rounded bg-gray-500/10 border border-[#2a3140] text-gray-400 text-[11px]">未中奖</span>
    );
  }

  // 注释：渲染命中个数摘要
  // 时间：2026/12/30 20:00
  function renderHitCount(frontCount: number, backCount: number) {
    return (
      <span className="text-[11px] text-gray-400">
        命中前区 <span className="text-amber-300 font-mono">{frontCount}</span> 个 · 后区{' '}
        <span className="text-amber-300 font-mono">{backCount}</span> 个
      </span>
    );
  }

  // 注释：渲染开奖号码对比行
  // 时间：2026/12/30 20:00
  function renderDrawRow() {
    if (!item.drawn || !item.drawFrontNumbers) {
      return null;
    }
    const frontTone = resolveBallTone(item.lotteryType, 'front');
    const backTone = resolveBallTone(item.lotteryType, 'back');
    return (
      <div className="flex flex-wrap items-center gap-2">
        <span className="text-[11px] text-gray-500 w-16 shrink-0">本期开奖</span>
        <div className="flex flex-wrap items-center gap-1.5">
          {item.drawFrontNumbers.map(function renderDrawFront(num) {
            return <NumberBall key={`df-${num}`} number={num} tone={frontTone} size="sm" />;
          })}
          <span className="text-gray-600 mx-0.5">+</span>
          {(item.drawBackNumbers || []).map(function renderDrawBack(num) {
            return <NumberBall key={`db-${num}`} number={num} tone={backTone} size="sm" />;
          })}
        </div>
        {item.drawDate && <span className="text-[11px] text-gray-500">开奖日 {item.drawDate}</span>}
      </div>
    );
  }

  // 注释：渲染当时综合推荐结果与开奖对比
  // 时间：2026/12/30 20:00
  function renderRecommendationSection() {
    return (
      <div className="rounded-xl bg-[#10141c] border border-[#242b39] p-3 space-y-2.5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-white">
            <Sparkles className="w-3.5 h-3.5 text-amber-400" />
            当时预测结果 (综合推荐)
          </span>
          {renderPrizeBadge(Boolean(item.drawn), Boolean(item.won), item.prizeLevel)}
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <span className="text-[11px] text-gray-500 w-16 shrink-0">推荐号码</span>
          {renderMatchedNumberRow(
            item.frontNumbers,
            item.backNumbers,
            item.matchedFrontNumbers || [],
            item.matchedBackNumbers || []
          )}
        </div>
        {renderDrawRow()}
        {item.drawn ? (
          <div className="flex flex-wrap items-center gap-2">
            {renderHitCount(item.matchedFrontCount ?? 0, item.matchedBackCount ?? 0)}
            {item.prizeRule && (
              <span className={`text-[11px] ${item.won ? 'text-emerald-300/90' : 'text-gray-500'}`}>{item.prizeRule}</span>
            )}
          </div>
        ) : (
          <p className="text-[11px] text-gray-500">该期尚未开奖，开奖后将自动匹配开奖记录并标记命中号码</p>
        )}
      </div>
    );
  }

  // 注释：渲染大模型备选组合号码行
  // 时间：2026/12/30 18:10
  function renderAlternativeRow(alt: { frontNumbers: number[]; backNumbers: number[] }) {
    const frontTone = resolveBallTone(item.lotteryType, 'front');
    const backTone = resolveBallTone(item.lotteryType, 'back');
    return (
      <div className="flex flex-wrap items-center gap-1.5">
        {alt.frontNumbers.map(function renderFront(num) {
          return <NumberBall key={`af-${num}`} number={num} tone={frontTone} size="sm" />;
        })}
        <span className="text-gray-600 mx-0.5">+</span>
        {alt.backNumbers.map(function renderBack(num) {
          return <NumberBall key={`ab-${num}`} number={num} tone={backTone} size="sm" />;
        })}
      </div>
    );
  }

  // 注释：渲染当时大模型分析信息
  // 时间：2026/12/30 20:00
  function renderLlmSection() {
    const hasLlmContent = Boolean(
      item.llmUsed || item.llmPrompt || item.llmReply || item.llmReasoning
      || item.llmRequestPrompt || (item.llmAlternatives && item.llmAlternatives.length > 0)
    );
    if (!hasLlmContent) {
      return (
        <div className="rounded-xl bg-[#10141c] border border-[#242b39] p-3 text-[11px] text-gray-500">
          本次预测未启用大模型融合，结果由本地统计引擎生成
          {item.llmError && item.llmError !== '本次未请求大模型融合' && (
            <span className="block mt-1 text-amber-300/90">原因：{item.llmError}</span>
          )}
        </div>
      );
    }
    const replyText = item.llmReply || item.llmReasoning;
    const requestPrompt = item.llmRequestPrompt || item.llmPrompt;
    const alternatives = item.llmAlternatives || [];
    return (
      <div className="rounded-xl bg-[#10141c] border border-sky-500/30 p-3 space-y-2">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-sky-300">
            <BrainCircuit className="w-3.5 h-3.5" />
            大模型融合 · {item.llmProvider || '--'} / {item.llmModel || '--'}
            {!item.llmUsed && <span className="text-amber-300/90 font-normal">（解析失败，已降级本地算法）</span>}
          </span>
          {item.llmConfidence != null && (
            <span className="px-2 py-0.5 rounded-md bg-sky-500/15 text-sky-300 text-[11px]">置信度 {item.llmConfidence}%</span>
          )}
        </div>
        {requestPrompt && (
          <div className="rounded-lg bg-[#0b0f16] border border-[#242b39] px-2.5 py-2">
            <div className="text-[11px] text-gray-500 mb-1">
              {item.llmRequestPrompt ? '发送给 LLM 的完整提示词' : '预测提示词'}
            </div>
            <pre className="text-[11px] text-gray-300 leading-relaxed whitespace-pre-wrap break-words max-h-80 overflow-auto font-mono">
              {requestPrompt}
            </pre>
          </div>
        )}
        {replyText && (
          <div className="rounded-lg bg-[#0b0f16] border border-[#242b39] px-2.5 py-2">
            <div className="text-[11px] text-gray-500 mb-1">LLM 回复</div>
            <p className="text-[11px] text-gray-300 leading-relaxed whitespace-pre-wrap break-words">{replyText}</p>
          </div>
        )}
        {alternatives.length > 0 && (
          <div className="rounded-lg bg-[#0b0f16] border border-[#242b39] px-2.5 py-2 space-y-1.5">
            <div className="text-[11px] text-gray-500">大模型备选组合 ({alternatives.length} 注)</div>
            {alternatives.map(function renderAlt(alt, index) {
              return (
                <div key={index} className="flex flex-wrap items-center gap-2">
                  <span className="text-[11px] text-gray-500">备选 {index + 1}</span>
                  {renderAlternativeRow(alt)}
                </div>
              );
            })}
          </div>
        )}
        {item.llmError && item.llmError !== '本次未请求大模型融合' && (
          <p className="text-[11px] text-amber-300/90 break-words">{item.llmError}</p>
        )}
      </div>
    );
  }

  // 注释：渲染单注本地候选号码与开奖命中对比
  // 时间：2026/12/30 20:00
  function renderCandidateItem(candidate: PredictionCandidate, index: number) {
    const candidateDrawn = Boolean(item.drawn);
    const candidateWon = Boolean(candidate.won);
    return (
      <div key={`${candidate.strategy}-${index}`} className="rounded-xl bg-[#10141c] border border-[#242b39] p-3 space-y-2">
        <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
          <span className="font-medium text-gray-200">
            {index + 1}. {candidate.strategyName}
          </span>
          <div className="flex flex-wrap items-center gap-2">
            <span className="text-amber-300 font-mono">评分 {candidate.score}</span>
            {renderPrizeBadge(candidateDrawn, candidateWon, candidate.prizeLevel)}
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          {renderMatchedNumberRow(
            candidate.frontNumbers,
            candidate.backNumbers,
            candidate.matchedFrontNumbers || [],
            candidate.matchedBackNumbers || []
          )}
          {candidateDrawn && (
            <span className="text-[11px] text-gray-400">
              命中 {candidate.matchedFrontCount ?? 0} + {candidate.matchedBackCount ?? 0}
            </span>
          )}
        </div>
        {candidateDrawn && candidate.prizeRule && (
          <p className={`text-[11px] ${candidateWon ? 'text-emerald-300/90' : 'text-gray-500'}`}>{candidate.prizeRule}</p>
        )}
        {candidate.explanation && <p className="text-[11px] text-gray-500">{candidate.explanation}</p>}
      </div>
    );
  }

  // 注释：渲染本地统计引擎候选列表
  // 时间：2026/12/30 20:00
  function renderCandidatesSection() {
    const candidates = item.localCandidates || [];
    if (candidates.length === 0) {
      return (
        <div className="rounded-xl bg-[#10141c] border border-[#242b39] p-3 text-[11px] text-gray-500">
          暂无本地统计引擎候选记录
        </div>
      );
    }
    return (
      <div className="space-y-2.5">
        <div className="flex flex-wrap items-center gap-2">
          <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-white">
            <ListChecks className="w-3.5 h-3.5 text-rose-400" />
            本地统计引擎候选 ({candidates.length} 注)
          </span>
          {item.drawn && (
            <span className="text-[11px] text-gray-500 flex items-center gap-1">
              <Target className="w-3 h-3 text-amber-400" />
              高亮球为命中开奖号码
            </span>
          )}
        </div>
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-2.5">
          {candidates.map(renderCandidateItem)}
        </div>
      </div>
    );
  }

  return (
    <div className="mx-4 mb-3 mt-1 rounded-xl bg-[#12161f] border border-[#2a3140] p-3 space-y-3">
      {renderRecommendationSection()}
      {renderLlmSection()}
      {renderCandidatesSection()}
    </div>
  );
}
