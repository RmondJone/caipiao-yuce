import React from 'react';
import type { Metadata } from 'next';
import { DashboardClient } from '@/components/lottery/DashboardClient';

export const metadata: Metadata = {
  title: '彩预测 - 双色球与大乐透数据分析预测平台',
  description: '自动同步双色球、大乐透历史开奖，提供下期号码预测、中奖查询、往期号码匹配统计，并支持自由接入大模型进行融合分析。',
};

const jsonLd = {
  '@context': 'https://schema.org',
  '@type': 'WebSite',
  name: '彩预测',
  url: 'https://caipiao-yuce.local',
  description: '双色球与大乐透数据分析、号码预测、中奖查询与历史匹配平台',
};

// 注释：首页 Server Component，注入站点结构化数据并渲染工作台
// 时间：2026/12/30 10:00
// 作者：郭翰林
export default function HomePage() {
  return (
    <>
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(jsonLd) }}
      />
      <DashboardClient />
    </>
  );
}
