'use client';

import React, { useCallback, useEffect, useRef, useState } from 'react';
import jsQR from 'jsqr';
import { Camera, ImageUp, Loader2, RefreshCw, X } from 'lucide-react';

interface TicketQrScannerModalProps {
  open: boolean;
  title?: string;
  hint?: string;
  onClose: () => void;
  onDecode: (raw: string) => boolean;
}

type CameraState = 'idle' | 'starting' | 'scanning' | 'error';

// 注释：彩票票据二维码扫描弹窗 (支持摄像头扫码与相册图片识别)
// 时间：2026/12/30 16:00
// 作者：郭翰林
export function TicketQrScannerModal({
  open,
  title = '扫码识别彩票号码',
  hint = '将彩票上的二维码对准取景框，识别后会自动查询是否中奖',
  onClose,
  onDecode,
}: TicketQrScannerModalProps) {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const rafRef = useRef<number>(0);
  const sessionRef = useRef<number>(0);
  const lastRejectedRef = useRef<string>('');
  const onDecodeRef = useRef(onDecode);
  const [cameraState, setCameraState] = useState<CameraState>('idle');
  const [statusText, setStatusText] = useState<string>('准备开启摄像头...');
  const [errorText, setErrorText] = useState<string>('');
  const [decodingImage, setDecodingImage] = useState<boolean>(false);

  useEffect(function syncDecodeCallback() {
    onDecodeRef.current = onDecode;
  }, [onDecode]);

  // 注释：停止摄像头流与扫描循环
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  const stopCamera = useCallback(function stopCamera() {
    sessionRef.current += 1;
    if (rafRef.current) {
      window.cancelAnimationFrame(rafRef.current);
      rafRef.current = 0;
    }
    if (streamRef.current) {
      streamRef.current.getTracks().forEach(function stopTrack(track) {
        track.stop();
      });
      streamRef.current = null;
    }
    if (videoRef.current) {
      videoRef.current.srcObject = null;
    }
  }, []);

  // 注释：处理识别到的二维码文本
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  const handleDecodedText = useCallback(function handleDecodedText(raw: string): boolean {
    const text = (raw || '').trim();
    if (!text || text === lastRejectedRef.current) {
      return false;
    }
    const accepted = onDecodeRef.current(text);
    if (accepted) {
      stopCamera();
      return true;
    }
    lastRejectedRef.current = text;
    setStatusText('二维码已识别，但未解析出完整号码，请对准清晰二维码重试或手动选号');
    return false;
  }, [stopCamera]);

  // 注释：启动摄像头并逐帧扫描二维码
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  const startCamera = useCallback(async function startCamera() {
    stopCamera();
    setErrorText('');
    setStatusText('正在开启摄像头...');
    setCameraState('starting');
    lastRejectedRef.current = '';
    if (!navigator.mediaDevices?.getUserMedia) {
      setCameraState('error');
      setErrorText('当前环境不支持摄像头调用，可改用相册图片识别');
      return;
    }
    try {
      const session = sessionRef.current;
      const stream = await navigator.mediaDevices.getUserMedia({
        video: { facingMode: { ideal: 'environment' } },
        audio: false,
      });
      if (session !== sessionRef.current) {
        stream.getTracks().forEach(function stopStaleTrack(track) {
          track.stop();
        });
        return;
      }
      streamRef.current = stream;
      const video = videoRef.current;
      if (!video) {
        stopCamera();
        return;
      }
      video.srcObject = stream;
      await video.play();
      setCameraState('scanning');
      setStatusText('请将票据二维码对准取景框');

      const scanFrame = function scanFrame() {
        const currentVideo = videoRef.current;
        const canvas = canvasRef.current;
        if (!currentVideo || !canvas || currentVideo.readyState < 2) {
          rafRef.current = window.requestAnimationFrame(scanFrame);
          return;
        }
        const width = Math.min(currentVideo.videoWidth, 720) || 640;
        const height = Math.round((currentVideo.videoHeight / (currentVideo.videoWidth || 640)) * width) || 480;
        canvas.width = width;
        canvas.height = height;
        const ctx = canvas.getContext('2d', { willReadFrequently: true });
        if (!ctx) {
          return;
        }
        ctx.drawImage(currentVideo, 0, 0, width, height);
        const imageData = ctx.getImageData(0, 0, width, height);
        const code = jsQR(imageData.data, imageData.width, imageData.height, { inversionAttempts: 'attemptBoth' });
        if (code?.data) {
          const accepted = handleDecodedText(code.data);
          if (accepted) {
            return;
          }
        }
        rafRef.current = window.requestAnimationFrame(scanFrame);
      };
      rafRef.current = window.requestAnimationFrame(scanFrame);
    } catch (err) {
      setCameraState('error');
      const message = err instanceof Error ? err.message : '';
      setErrorText(message && /permission|denied|NotAllowed/i.test(message)
        ? '摄像头权限被拒绝，请在浏览器设置中允许访问摄像头，或改用相册图片识别'
        : '无法开启摄像头，可改用相册图片识别');
    }
  }, [handleDecodedText, stopCamera]);

  useEffect(function manageCameraLifecycle() {
    if (!open) {
      stopCamera();
      setCameraState('idle');
      setStatusText('准备开启摄像头...');
      setErrorText('');
      return undefined;
    }
    startCamera();
    return function cleanupCamera() {
      stopCamera();
    };
  }, [open, startCamera, stopCamera]);

  // 注释：从相册图片中识别二维码
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  function handleSelectImage(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) {
      return;
    }
    setDecodingImage(true);
    setErrorText('');
    setStatusText('正在识别图片中的二维码...');
    const objectUrl = URL.createObjectURL(file);
    const image = new Image();
    image.onload = function handleImageLoad() {
      URL.revokeObjectURL(objectUrl);
      const canvas = canvasRef.current;
      const ctx = canvas?.getContext('2d', { willReadFrequently: true });
      if (!canvas || !ctx) {
        setDecodingImage(false);
        return;
      }
      const scale = Math.min(1, 1280 / Math.max(image.width, image.height));
      const width = Math.max(1, Math.round(image.width * scale));
      const height = Math.max(1, Math.round(image.height * scale));
      canvas.width = width;
      canvas.height = height;
      ctx.drawImage(image, 0, 0, width, height);
      const imageData = ctx.getImageData(0, 0, width, height);
      const code = jsQR(imageData.data, width, height, { inversionAttempts: 'attemptBoth' });
      setDecodingImage(false);
      if (code?.data) {
        const accepted = onDecodeRef.current(code.data.trim());
        if (accepted) {
          return;
        }
        setStatusText('已识别二维码，但未解析出完整号码，请更换图片或手动选号');
        return;
      }
      setErrorText('未在图片中识别到二维码，请换一张清晰完整的彩票二维码图片');
    };
    image.onerror = function handleImageError() {
      URL.revokeObjectURL(objectUrl);
      setDecodingImage(false);
      setErrorText('图片加载失败，请重新选择');
    };
    image.src = objectUrl;
  }

  if (!open) {
    return null;
  }

  // 注释：渲染取景框与提示状态
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  function renderCameraArea() {
    return (
      <div className="space-y-3">
        <div className="relative w-full aspect-[4/3] rounded-xl overflow-hidden bg-black border border-[#242b39]">
          <video ref={videoRef} playsInline muted className={`w-full h-full object-cover ${cameraState === 'scanning' ? 'opacity-100' : 'opacity-30'}`} />
          <div className="pointer-events-none absolute inset-0 flex items-center justify-center">
            <div className="w-44 h-44 sm:w-52 sm:h-52 rounded-2xl border-2 border-amber-400/80 shadow-[0_0_0_9999px_rgba(0,0,0,0.35)]" />
          </div>
          {cameraState === 'starting' && (
            <div className="absolute inset-0 flex items-center justify-center text-xs text-gray-300 gap-2">
              <Loader2 className="w-4 h-4 animate-spin" />
              正在开启摄像头...
            </div>
          )}
        </div>
        <p className="text-xs text-gray-400 leading-relaxed">{statusText}</p>
        {errorText && (
          <div className="rounded-lg bg-rose-500/10 border border-rose-500/30 px-3 py-2 text-xs text-rose-200 leading-relaxed">
            {errorText}
          </div>
        )}
      </div>
    );
  }

  // 注释：渲染底部操作按钮
  // 时间：2026/12/30 16:00
  // 作者：郭翰林
  function renderActions() {
    return (
      <div className="flex flex-col sm:flex-row gap-2">
        <label className="flex-1 inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-lg text-sm font-medium bg-[#0f131b] border border-[#2a3140] text-gray-200 cursor-pointer hover:border-amber-500/60 active:scale-[0.99]">
          {decodingImage ? <Loader2 className="w-4 h-4 animate-spin" /> : <ImageUp className="w-4 h-4" />}
          {decodingImage ? '正在识别图片...' : '从相册选择二维码图片'}
          <input type="file" accept="image/*" className="hidden" onChange={handleSelectImage} disabled={decodingImage} />
        </label>
        <button
          type="button"
          onClick={startCamera}
          className="flex-1 inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-lg text-sm font-medium bg-gradient-to-r from-rose-600 to-amber-500 text-white active:scale-[0.99]"
        >
          <RefreshCw className="w-4 h-4" />
          重新开启摄像头
        </button>
      </div>
    );
  }

  return (
    <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-end sm:items-center justify-center p-0 sm:p-4">
      <div className="w-full sm:max-w-md bg-[#161a22] border border-[#2a3140] rounded-t-2xl sm:rounded-2xl shadow-2xl max-h-[92vh] overflow-y-auto pb-[env(safe-area-inset-bottom)] sm:pb-0">
        <div className="sticky top-0 z-10 flex items-center justify-between gap-3 px-4 py-3 border-b border-[#2a3140] bg-[#161a22]">
          <div className="flex items-center gap-2 min-w-0">
            <Camera className="w-4 h-4 text-amber-400 shrink-0" />
            <h3 className="text-sm font-semibold text-white truncate">{title}</h3>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="关闭扫码"
            className="p-1.5 rounded-lg text-gray-400 hover:text-white hover:bg-[#0f131b] shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
        <div className="p-4 space-y-4">
          <p className="text-xs text-gray-500 leading-relaxed">{hint}</p>
          {renderCameraArea()}
          {renderActions()}
        </div>
      </div>
      <canvas ref={canvasRef} className="hidden" />
    </div>
  );
}
