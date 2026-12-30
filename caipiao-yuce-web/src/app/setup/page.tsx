import React from 'react';
import type { Metadata } from 'next';
import { SetupAccountForm } from '@/components/auth/SetupAccountForm';

export const metadata: Metadata = {
  title: '首次安全初始化 - 彩预测',
  description: '设置彩预测彩票数据分析与预测平台的管理员用户名与登录密码，开启本地安全防护。',
};

// 注释：首次进入强制初始化页面 (Server Component Shell)
// 时间：2026/12/30 10:00
// 作者：郭翰林
export default function SetupPage() {
  return (
    <main className="min-h-screen bg-[#0d0f14] text-[#eef1f6] flex flex-col items-center justify-center p-4">
      <SetupAccountForm />
      <footer className="mt-6 text-center text-xs text-gray-500">
        彩预测 · Lottery Insight © 2026 · 单管理员安全防护模式 · 初始化后自动锁定注册入口
      </footer>
    </main>
  );
}
