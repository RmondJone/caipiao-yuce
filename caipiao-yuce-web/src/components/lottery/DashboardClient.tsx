'use client';

import React, { useEffect, useState } from 'react';
import { Activity, BarChart3, BookOpen, BrainCircuit, Database, LogOut, ShieldCheck, Trophy } from 'lucide-react';
import { useAuth } from '@/components/auth/AuthProvider';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import type { LotteryTypeMeta } from '@/lib/modules/lottery/models/response/lotteryType.response';
import { DrawHistoryPanel } from './DrawHistoryPanel';
import { PredictionPanel } from './PredictionPanel';
import { PrizeCheckPanel } from './PrizeCheckPanel';
import { HistoryMatchPanel } from './HistoryMatchPanel';
import { NumberBookPanel } from './NumberBookPanel';
import { LlmSettingsPanel } from './LlmSettingsPanel';
import { AccountSecurityPanel } from './AccountSecurityPanel';

type TabKey = 'draws' | 'predict' | 'prize' | 'match' | 'book' | 'llm' | 'security';

const TABS: Array<{ key: TabKey; label: string; icon: React.ReactNode }> = [
  { key: 'draws', label: '开奖数据', icon: <Database className="w-4 h-4" /> },
  { key: 'predict', label: '号码预测', icon: <BrainCircuit className="w-4 h-4" /> },
  { key: 'prize', label: '中奖查询', icon: <Trophy className="w-4 h-4" /> },
  { key: 'match', label: '历史匹配', icon: <BarChart3 className="w-4 h-4" /> },
  { key: 'book', label: '号码簿', icon: <BookOpen className="w-4 h-4" /> },
  { key: 'llm', label: '大模型接入', icon: <Activity className="w-4 h-4" /> },
  { key: 'security', label: '账户安全', icon: <ShieldCheck className="w-4 h-4" /> },
];

// 注释：彩票预测系统主工作台组件
// 时间：2026/12/30 10:00
// 作者：郭翰林
export function DashboardClient() {
  const { username, logout } = useAuth();
  const [activeTab, setActiveTab] = useState<TabKey>('draws');
  const [types, setTypes] = useState<LotteryTypeMeta[]>([]);
  const [typesLoading, setTypesLoading] = useState<boolean>(true);
  const [typesError, setTypesError] = useState<string>('');

  // 注释：加载支持的彩种元数据
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  async function loadTypes() {
    setTypesLoading(true);
    setTypesError('');
    try {
      const res = await NetWorkController.getLotteryTypes();
      if (res?.code === 200 && res.data) {
        setTypes(res.data);
      } else {
        setTypesError(res?.message || '加载彩种规则失败');
      }
    } catch (err) {
      setTypesError(err instanceof Error ? err.message : '加载彩种规则失败');
    } finally {
      setTypesLoading(false);
    }
  }

  useEffect(function initDashboard() {
    loadTypes();
  }, []);

  // 注释：渲染顶部导航栏
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderHeader() {
    return (
      <header className="sticky top-0 z-40 border-b border-[#2a3140] bg-[#0d0f14]/95 backdrop-blur">
        <div className="max-w-7xl mx-auto px-3 sm:px-4 py-2.5 sm:py-3 flex items-center justify-between gap-2 sm:gap-4">
          <div className="flex items-center gap-2.5 sm:gap-3 min-w-0">
            <div className="w-9 h-9 sm:w-10 sm:h-10 rounded-xl bg-gradient-to-br from-rose-500 to-amber-500 flex items-center justify-center shadow-lg shadow-rose-900/30 shrink-0">
              <span className="text-white font-black text-base sm:text-lg">彩</span>
            </div>
            <div className="min-w-0">
              <h1 className="text-sm sm:text-base font-bold text-white tracking-wide truncate">彩预测 · Lottery Insight</h1>
              <p className="hidden sm:block text-[11px] text-gray-500 truncate">双色球 / 大乐透 数据分析与预测平台</p>
            </div>
          </div>
          <div className="flex items-center gap-2 sm:gap-3 shrink-0">
            <span className="hidden sm:inline-flex items-center gap-1.5 text-xs text-gray-400 px-2.5 py-1.5 rounded-lg bg-[#161a22] border border-[#2a3140]">
              <ShieldCheck className="w-3.5 h-3.5 text-emerald-400" />
              {username || 'admin'}
            </span>
            <button
              type="button"
              onClick={function handleLogout() {
                logout(false);
              }}
              className="inline-flex items-center gap-1.5 px-2.5 sm:px-3 py-1.5 rounded-lg text-xs text-gray-300 bg-[#161a22] border border-[#2a3140] hover:border-rose-500/60 hover:text-rose-300 transition-colors active:scale-[0.98]"
            >
              <LogOut className="w-3.5 h-3.5" />
              退出
            </button>
          </div>
        </div>
        <nav className="max-w-7xl mx-auto px-3 sm:px-4 pb-2 flex items-center gap-1.5 overflow-x-auto no-scrollbar">
          {TABS.map(function renderTab(tab) {
            const isActive = activeTab === tab.key;
            return (
              <button
                key={tab.key}
                type="button"
                onClick={function handleTabClick() {
                  setActiveTab(tab.key);
                }}
                className={`inline-flex items-center gap-1.5 px-3 sm:px-3.5 py-2 rounded-lg text-xs font-medium whitespace-nowrap transition-all active:scale-[0.98] ${
                  isActive
                    ? 'bg-gradient-to-r from-rose-600 to-amber-500 text-white shadow-lg shadow-rose-900/20'
                    : 'text-gray-400 hover:text-white hover:bg-[#161a22]'
                }`}
              >
                {tab.icon}
                {tab.label}
              </button>
            );
          })}
        </nav>
      </header>
    );
  }

  // 注释：渲染当前激活的功能面板
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderActivePanel() {
    if (typesLoading) {
      return (
        <div className="p-10 text-center text-sm text-gray-400">正在加载彩种规则...</div>
      );
    }
    if (typesError || types.length === 0) {
      return (
        <div className="p-8 rounded-2xl bg-[#161a22] border border-rose-500/30 text-center space-y-3">
          <p className="text-sm text-rose-300">{typesError || '未获取到彩种规则'}</p>
          <button
            type="button"
            onClick={loadTypes}
            className="px-4 py-2 rounded-lg text-xs font-medium bg-rose-600 hover:bg-rose-500 text-white"
          >
            重新加载
          </button>
        </div>
      );
    }
    if (activeTab === 'draws') {
      return <DrawHistoryPanel types={types} />;
    }
    if (activeTab === 'predict') {
      return <PredictionPanel types={types} />;
    }
    if (activeTab === 'prize') {
      return <PrizeCheckPanel types={types} />;
    }
    if (activeTab === 'match') {
      return <HistoryMatchPanel types={types} />;
    }
    if (activeTab === 'book') {
      return <NumberBookPanel types={types} />;
    }
    if (activeTab === 'llm') {
      return <LlmSettingsPanel />;
    }
    return <AccountSecurityPanel />;
  }

  return (
    <div className="min-h-screen bg-[#0d0f14] text-[#eef1f6]">
      {renderHeader()}
      <main className="max-w-7xl mx-auto px-3 sm:px-4 py-4 sm:py-6 h5-safe-bottom">
        {renderActivePanel()}
        <footer className="mt-10 pb-6 text-center text-[11px] text-gray-600 leading-relaxed">
          彩票开奖为独立随机事件，本站所有统计与预测仅用于数据分析研究与娱乐参考，不构成任何投注建议，请理性购彩。
        </footer>
      </main>
    </div>
  );
}
