import type { Metadata, Viewport } from "next";
import "./globals.css";
import { AuthProvider } from "@/components/auth/AuthProvider";
import { ToastProvider } from "@/components/common/ToastProvider";

export const metadata: Metadata = {
  title: "彩预测 - 双色球与大乐透数据分析预测平台",
  description: "支持双色球、大乐透开奖数据同步、下期号码预测、中奖查询、历史号码匹配统计，并支持自由接入大模型融合分析。",
};

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  maximumScale: 1,
  userScalable: false,
  viewportFit: "cover",
  themeColor: "#0d0f14",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="zh-CN">
      <body className="min-h-screen bg-[#0d0f14] text-[#eef1f6]">
        <ToastProvider>
          <AuthProvider>{children}</AuthProvider>
        </ToastProvider>
      </body>
    </html>
  );
}
