import React from 'react';
import type { Metadata } from 'next';
import { LoginForm } from '@/components/auth/LoginForm';

export const metadata: Metadata = {
  title: '系统登录 - 彩预测',
  description: '登录彩预测彩票数据分析与预测平台，支持 TOTP 2FA 双重认证与自动续签。',
};

// 注释：系统登录独立页面 (Server Component Shell)
// 时间：2026/12/30 10:00
// 作者：郭翰林
export default function LoginPage() {
  return (
    <main className="min-h-screen bg-[#0d0f14] text-[#eef1f6] flex flex-col items-center justify-center p-4">
      <LoginForm />
      <footer className="mt-6 text-center text-xs text-gray-500">
        彩预测 · Lottery Insight © 2026 · 全链路 JWT + 2FA 鉴权保护 · 7 天滑动自动续签
      </footer>
    </main>
  );
}
