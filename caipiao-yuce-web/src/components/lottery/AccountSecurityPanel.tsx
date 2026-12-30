'use client';

import React, { useEffect, useState } from 'react';
import QRCode from 'qrcode';
import { KeyRound, Loader2, LogOut, QrCode, Save, ShieldCheck, ShieldOff } from 'lucide-react';
import { NetWorkController } from '@/lib/axios/NetWorkController';
import { useToast } from '@/components/common/ToastProvider';
import { useAuth } from '@/components/auth/AuthProvider';
import type { AuthProfileResponse, TotpSetupResponse } from '@/lib/modules/auth/models/response/authProfile.response';

// 注释：账户安全设置面板 (修改密码/用户名、TOTP 2FA、全局登出)
// 时间：2026/12/30 10:00
// 作者：郭翰林
export function AccountSecurityPanel() {
  const { showToast } = useToast();
  const { completeAuthSession, logout, syncProfileMeta } = useAuth();
  const [profile, setProfile] = useState<AuthProfileResponse | null>(null);
  const [loading, setLoading] = useState<boolean>(true);

  const [currentPassword, setCurrentPassword] = useState<string>('');
  const [newUsername, setNewUsername] = useState<string>('');
  const [newPassword, setNewPassword] = useState<string>('');
  const [confirmPassword, setConfirmPassword] = useState<string>('');
  const [totpCodeForUpdate, setTotpCodeForUpdate] = useState<string>('');
  const [updating, setUpdating] = useState<boolean>(false);

  const [setupPassword, setSetupPassword] = useState<string>('');
  const [setupData, setSetupData] = useState<TotpSetupResponse | null>(null);
  const [qrDataUrl, setQrDataUrl] = useState<string>('');
  const [enableCode, setEnableCode] = useState<string>('');
  const [settingUp, setSettingUp] = useState<boolean>(false);
  const [enabling, setEnabling] = useState<boolean>(false);

  const [disablePassword, setDisablePassword] = useState<string>('');
  const [disableCode, setDisableCode] = useState<string>('');
  const [disabling, setDisabling] = useState<boolean>(false);

  // 注释：加载账户资料
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  async function loadProfile() {
    try {
      const res = await NetWorkController.getAuthProfile();
      if (res?.code === 200 && res.data) {
        setProfile(res.data);
        setNewUsername(res.data.username || '');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '加载账户资料失败', 'error');
    } finally {
      setLoading(false);
    }
  }

  useEffect(function initProfile() {
    loadProfile();
  }, []);

  useEffect(function renderQrWhenSetup() {
    if (!setupData?.otpauthUri) {
      setQrDataUrl('');
      return;
    }
    QRCode.toDataURL(setupData.otpauthUri, { width: 180, margin: 1 })
      .then(function handleQr(dataUrl) {
        setQrDataUrl(dataUrl);
      })
      .catch(function handleQrError() {
        setQrDataUrl('');
      });
  }, [setupData]);

  // 注释：提交修改用户名与密码
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  async function handleUpdateCredentials(e: React.FormEvent) {
    e.preventDefault();
    if (!currentPassword || !newPassword) {
      showToast('请填写当前密码与新密码', 'error');
      return;
    }
    if (newPassword.length < 8) {
      showToast('新密码长度至少 8 位', 'error');
      return;
    }
    if (newPassword !== confirmPassword) {
      showToast('两次输入的新密码不一致', 'error');
      return;
    }
    setUpdating(true);
    try {
      const res = await NetWorkController.updatePassword({
        currentPassword,
        newUsername: newUsername.trim() || undefined,
        newPassword,
        totpCode: totpCodeForUpdate.trim() || undefined,
      });
      if (res?.code === 200 && res.data) {
        completeAuthSession(res.data);
        syncProfileMeta({ username: res.data.username });
        showToast('账户凭证已更新，旧会话已全部失效', 'success');
        setCurrentPassword('');
        setNewPassword('');
        setConfirmPassword('');
        setTotpCodeForUpdate('');
        await loadProfile();
      } else {
        showToast(res?.message || '更新失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '更新请求失败', 'error');
    } finally {
      setUpdating(false);
    }
  }

  // 注释：发起 2FA 绑定
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  async function handleSetup2Fa(e: React.FormEvent) {
    e.preventDefault();
    if (!setupPassword) {
      showToast('请输入当前密码', 'error');
      return;
    }
    setSettingUp(true);
    try {
      const res = await NetWorkController.setup2Fa({ currentPassword: setupPassword });
      if (res?.code === 200 && res.data) {
        setSetupData(res.data);
        setSetupPassword('');
      } else {
        showToast(res?.message || '生成 2FA 密钥失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '请求失败', 'error');
    } finally {
      setSettingUp(false);
    }
  }

  // 注释：确认启用 2FA
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  async function handleEnable2Fa(e: React.FormEvent) {
    e.preventDefault();
    if (!/^\d{6}$/.test(enableCode)) {
      showToast('请输入 6 位数字动态验证码', 'error');
      return;
    }
    setEnabling(true);
    try {
      const res = await NetWorkController.enable2Fa({ code: enableCode });
      if (res?.code === 200) {
        showToast('已成功开启 2FA 双重认证', 'success');
        setSetupData(null);
        setEnableCode('');
        setQrDataUrl('');
        syncProfileMeta({ totpEnabled: true });
        await loadProfile();
      } else {
        showToast(res?.message || '启用失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '请求失败', 'error');
    } finally {
      setEnabling(false);
    }
  }

  // 注释：关闭 2FA
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  async function handleDisable2Fa(e: React.FormEvent) {
    e.preventDefault();
    if (!disablePassword || !/^\d{6}$/.test(disableCode)) {
      showToast('请输入当前密码和 6 位动态验证码', 'error');
      return;
    }
    setDisabling(true);
    try {
      const res = await NetWorkController.disable2Fa({ currentPassword: disablePassword, code: disableCode });
      if (res?.code === 200) {
        showToast('已关闭 2FA 双重认证', 'success');
        setDisablePassword('');
        setDisableCode('');
        syncProfileMeta({ totpEnabled: false });
        await loadProfile();
      } else {
        showToast(res?.message || '关闭失败', 'error');
      }
    } catch (err) {
      showToast(err instanceof Error ? err.message : '请求失败', 'error');
    } finally {
      setDisabling(false);
    }
  }

  // 注释：渲染账户资料卡片
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderProfileCard() {
    return (
      <div className="rounded-2xl bg-[#161a22] border border-[#2a3140] p-5 flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-emerald-500/15 border border-emerald-500/30 flex items-center justify-center">
            <ShieldCheck className="w-5 h-5 text-emerald-400" />
          </div>
          <div>
            <div className="text-sm font-bold text-white">{profile?.username || '--'}</div>
            <div className="text-[11px] text-gray-500">
              创建于 {profile?.createTime || '--'} · 最后登录 {profile?.lastLoginTime || '--'}
            </div>
          </div>
        </div>
        <div className="flex items-center gap-2">
          <span className={`px-2.5 py-1 rounded-lg text-[11px] ${profile?.totpEnabled ? 'bg-emerald-500/15 text-emerald-300' : 'bg-gray-500/15 text-gray-400'}`}>
            {profile?.totpEnabled ? '2FA 已开启' : '2FA 未开启'}
          </span>
          <button
            type="button"
            onClick={function handleLogoutAll() {
              logout(true);
            }}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs bg-[#0f131b] border border-[#2a3140] text-gray-300 hover:border-rose-500/60 hover:text-rose-300"
          >
            <LogOut className="w-3.5 h-3.5" />
            退出全部设备
          </button>
        </div>
      </div>
    );
  }

  // 注释：渲染修改用户名与密码表单
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderCredentialForm() {
    return (
      <form onSubmit={handleUpdateCredentials} className="rounded-2xl bg-[#161a22] border border-[#2a3140] p-4 sm:p-5 space-y-4">
        <h3 className="text-sm font-semibold text-white flex items-center gap-2">
          <KeyRound className="w-4 h-4 text-amber-400" />
          修改用户名与登录密码
        </h3>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {renderInput('当前登录密码', currentPassword, setCurrentPassword, 'password', '请输入当前密码')}
          {renderInput('新用户名', newUsername, setNewUsername, 'text', '3-32位字母数字下划线')}
          {renderInput('新密码', newPassword, setNewPassword, 'password', '至少 8 位')}
          {renderInput('确认新密码', confirmPassword, setConfirmPassword, 'password', '再次输入新密码')}
          {profile?.totpEnabled && renderInput('2FA 动态验证码', totpCodeForUpdate, setTotpCodeForUpdate, 'text', '6 位动态验证码')}
        </div>
        <button
          type="submit"
          disabled={updating}
          className="w-full sm:w-auto inline-flex items-center justify-center gap-2 px-5 py-2.5 sm:py-2 rounded-lg text-sm font-semibold bg-gradient-to-r from-rose-600 to-amber-500 text-white hover:opacity-90 disabled:opacity-50 active:scale-[0.99]"
        >
          {updating ? <Loader2 className="w-4 h-4 animate-spin" /> : <Save className="w-4 h-4" />}
          {updating ? '正在更新...' : '保存账户凭证'}
        </button>
      </form>
    );
  }

  // 注释：渲染通用输入项
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderInput(label: string, value: string, setter: (value: string) => void, type: string, placeholder: string) {
    return (
      <div>
        <label className="block text-[11px] text-gray-500 mb-1">{label}</label>
        <input
          type={type}
          value={value}
          onChange={function handleInput(e) {
            setter(e.target.value);
          }}
          placeholder={placeholder}
          autoComplete="off"
          className="w-full bg-[#0f131b] border border-[#2a3140] focus:border-rose-500 rounded-lg px-3 py-2 text-sm text-white placeholder-gray-600 focus:outline-none"
        />
      </div>
    );
  }

  // 注释：渲染 2FA 绑定区域
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderSetup2FaCard() {
    if (profile?.totpEnabled) {
      return null;
    }
    if (setupData) {
      return (
        <div className="rounded-2xl bg-[#161a22] border border-sky-500/30 p-5 space-y-4">
          <h3 className="text-sm font-semibold text-white flex items-center gap-2">
            <QrCode className="w-4 h-4 text-sky-400" />
            扫码绑定身份验证器
          </h3>
          <div className="flex flex-wrap gap-5 items-start">
            {qrDataUrl && (
              <img src={qrDataUrl} alt="2FA 二维码" className="w-40 h-40 rounded-xl bg-white p-2" />
            )}
            <div className="space-y-2 text-xs text-gray-300 min-w-[220px] flex-1">
              <div>
                密钥：<span className="font-mono text-amber-300 break-all">{setupData.secret}</span>
              </div>
              <div className="break-all text-gray-500">otpauth：{setupData.otpauthUri}</div>
            </div>
          </div>
          <form onSubmit={handleEnable2Fa} className="flex flex-wrap items-end gap-3">
            <div>
              <label className="block text-[11px] text-gray-500 mb-1">输入验证器当前 6 位动态码</label>
              <input
                type="text"
                value={enableCode}
                onChange={function handleEnableCode(e) {
                  setEnableCode(e.target.value.replace(/\D/g, '').slice(0, 6));
                }}
                placeholder="000000"
                className="w-40 bg-[#0f131b] border border-[#2a3140] focus:border-sky-400 rounded-lg px-3 py-2 text-center tracking-[0.3em] font-mono text-white focus:outline-none"
              />
            </div>
            <button
              type="submit"
              disabled={enabling}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium bg-sky-600 hover:bg-sky-500 text-white disabled:opacity-50"
            >
              {enabling ? <Loader2 className="w-4 h-4 animate-spin" /> : <ShieldCheck className="w-4 h-4" />}
              确认开启 2FA
            </button>
            <button
              type="button"
              onClick={function handleCancelSetup() {
                setSetupData(null);
                setEnableCode('');
              }}
              className="px-4 py-2 rounded-lg text-xs text-gray-400 hover:text-white"
            >
              取消
            </button>
          </form>
        </div>
      );
    }
    return (
      <form onSubmit={handleSetup2Fa} className="rounded-2xl bg-[#161a22] border border-[#2a3140] p-4 sm:p-5 space-y-4">
        <h3 className="text-sm font-semibold text-white flex items-center gap-2">
          <QrCode className="w-4 h-4 text-sky-400" />
          开启 TOTP 2FA 双重认证
        </h3>
        <p className="text-xs text-gray-500">开启后每次登录需额外输入身份验证器生成的 6 位动态验证码。</p>
        <div className="flex flex-wrap items-end gap-3">
          <div className="w-full max-w-sm">
            {renderInput('当前登录密码', setupPassword, setSetupPassword, 'password', '验证身份后生成密钥')}
          </div>
          <button
            type="submit"
            disabled={settingUp}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium bg-sky-600 hover:bg-sky-500 text-white disabled:opacity-50"
          >
            {settingUp ? <Loader2 className="w-4 h-4 animate-spin" /> : <QrCode className="w-4 h-4" />}
            生成 2FA 绑定信息
          </button>
        </div>
      </form>
    );
  }

  // 注释：渲染关闭 2FA 区域
  // 时间：2026/12/30 10:00
  // 作者：郭翰林
  function renderDisable2FaCard() {
    if (!profile?.totpEnabled) {
      return null;
    }
    return (
      <form onSubmit={handleDisable2Fa} className="rounded-2xl bg-[#161a22] border border-[#2a3140] p-4 sm:p-5 space-y-4">
        <h3 className="text-sm font-semibold text-white flex items-center gap-2">
          <ShieldOff className="w-4 h-4 text-rose-400" />
          关闭 TOTP 2FA 双重认证
        </h3>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {renderInput('当前登录密码', disablePassword, setDisablePassword, 'password', '请输入当前密码')}
          {renderInput('6 位动态验证码', disableCode, setDisableCode, 'text', '000000')}
        </div>
        <button
          type="submit"
          disabled={disabling}
          className="inline-flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium bg-rose-600 hover:bg-rose-500 text-white disabled:opacity-50"
        >
          {disabling ? <Loader2 className="w-4 h-4 animate-spin" /> : <ShieldOff className="w-4 h-4" />}
          关闭 2FA
        </button>
      </form>
    );
  }

  if (loading) {
    return <div className="p-10 text-center text-sm text-gray-400">正在加载账户信息...</div>;
  }

  return (
    <div className="space-y-5">
      {renderProfileCard()}
      {renderCredentialForm()}
      {renderSetup2FaCard()}
      {renderDisable2FaCard()}
    </div>
  );
}
