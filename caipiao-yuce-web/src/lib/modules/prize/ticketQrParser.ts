import type { LotteryTypeMeta } from '../lottery/models/response/lotteryType.response';

export interface ParsedTicketQr {
  lotteryType: string;
  issue?: string;
  frontNumbers: number[];
  backNumbers: number[];
}

const TYPE_KEYS = ['lotteryType', 'lottery_type', 'gameType', 'gameName', 'type', 'name', '彩种'];
const ISSUE_KEYS = ['issue', 'period', 'expect', 'qihao', 'drawIssue', 'issueNo', '期号'];
const FRONT_KEYS = ['frontNumbers', 'front', 'frontBalls', 'red', 'redNumbers', 'redBalls', 'redBall', '红球', '前区'];
const BACK_KEYS = ['backNumbers', 'back', 'backBalls', 'blue', 'blueNumbers', 'blueBalls', 'blueBall', '蓝球', '后区'];

// 注释：识别二维码文本中的彩种标识
// 时间：2026/12/30 16:00
// 作者：郭翰林
function detectLotteryType(raw: string): string | undefined {
  if (/大乐透|超级大乐透|\bDLT\b/i.test(raw)) {
    return 'DLT';
  }
  if (/双色球|\bSSQ\b/i.test(raw)) {
    return 'SSQ';
  }
  const gameNoMatch = raw.match(/[?&]gameNo=(\d+)/i);
  if (gameNoMatch && gameNoMatch[1] === '85') {
    return 'DLT';
  }
  return undefined;
}

// 注释：统一期号为 7 位格式（5 位自动补 20 前缀）
// 时间：2026/12/30 16:00
// 作者：郭翰林
function normalizeIssue(rawIssue?: string): string | undefined {
  if (!rawIssue) {
    return undefined;
  }
  const digits = rawIssue.replace(/\D/g, '');
  if (digits.length === 7 && digits.startsWith('20')) {
    return digits;
  }
  if (digits.length === 5) {
    return `20${digits}`;
  }
  return undefined;
}

// 注释：从任意值中解析号码数组
// 时间：2026/12/30 16:00
// 作者：郭翰林
function toNumberList(value: unknown): number[] {
  if (Array.isArray(value)) {
    return value.reduce<number[]>(function flatten(acc, item) {
      return acc.concat(toNumberList(item));
    }, []);
  }
  if (typeof value === 'number' && Number.isFinite(value)) {
    return [Math.trunc(value)];
  }
  if (typeof value !== 'string') {
    return [];
  }
  const text = value.trim();
  if (!text) {
    return [];
  }
  if (/^\d+$/.test(text)) {
    if (text.length > 2 && text.length % 2 === 0) {
      const pairs: number[] = [];
      for (let index = 0; index < text.length; index += 2) {
        pairs.push(Number(text.slice(index, index + 2)));
      }
      return pairs;
    }
    return [Number(text)];
  }
  return text
    .split(/[^0-9]+/)
    .filter(function notEmpty(part) {
      return part.length > 0;
    })
    .map(function parsePart(part) {
      return Number(part);
    })
    .filter(function validNumber(num) {
      return Number.isFinite(num);
    });
}

// 注释：从键值记录中按别名读取字段
// 时间：2026/12/30 16:00
// 作者：郭翰林
function pickField(record: Record<string, unknown>, keys: string[]): unknown {
  for (const key of keys) {
    if (record[key] !== undefined && record[key] !== null && record[key] !== '') {
      return record[key];
    }
  }
  const lowerKeyMap = new Map<string, string>();
  Object.keys(record).forEach(function registerKey(key) {
    lowerKeyMap.set(key.toLowerCase(), key);
  });
  for (const key of keys) {
    const actualKey = lowerKeyMap.get(key.toLowerCase());
    if (actualKey) {
      const value = record[actualKey];
      if (value !== undefined && value !== null && value !== '') {
        return value;
      }
    }
  }
  return undefined;
}

// 注释：根据号码列表构建校验后的结果
// 时间：2026/12/30 16:00
// 作者：郭翰林
function buildResult(
  typeCode: string | undefined,
  issue: string | undefined,
  frontRaw: number[],
  backRaw: number[],
  fallbackType: LotteryTypeMeta,
  allTypes: LotteryTypeMeta[]
): ParsedTicketQr | null {
  const resolvedCode = typeCode || fallbackType.code;
  const meta = allTypes.find(function matchType(item) {
    return item.code === resolvedCode;
  }) || fallbackType;
  let frontSource = frontRaw;
  let backSource = backRaw;
  if (backSource.length === 0 && frontSource.length === meta.frontCount + meta.backCount) {
    backSource = frontSource.slice(meta.frontCount);
    frontSource = frontSource.slice(0, meta.frontCount);
  }
  const front = sanitizeNumbers(frontSource, meta.frontMax).slice(0, meta.frontCount);
  const back = sanitizeNumbers(backSource, meta.backMax).slice(0, meta.backCount);
  if (front.length !== meta.frontCount || back.length !== meta.backCount) {
    return null;
  }
  return {
    lotteryType: meta.code,
    issue: normalizeIssue(issue),
    frontNumbers: front,
    backNumbers: back,
  };
}

// 注释：去重排序并过滤合法区间内的号码
// 时间：2026/12/30 16:00
// 作者：郭翰林
function sanitizeNumbers(list: number[], max: number): number[] {
  const unique = new Set<number>();
  list.forEach(function collect(num) {
    if (Number.isInteger(num) && num >= 1 && num <= max) {
      unique.add(num);
    }
  });
  return Array.from(unique).sort(function ascending(a, b) {
    return a - b;
  });
}

// 注释：解析 JSON 或对象格式的二维码内容
// 时间：2026/12/30 16:00
// 作者：郭翰林
function parseFromRecord(
  record: Record<string, unknown>,
  fallbackType: LotteryTypeMeta,
  allTypes: LotteryTypeMeta[]
): ParsedTicketQr | null {
  const typeValue = pickField(record, TYPE_KEYS);
  const typeRaw = typeValue !== undefined ? String(typeValue) : '';
  const detectedType = detectLotteryType(typeRaw) || (typeRaw ? typeRaw.toUpperCase() : undefined);
  const issueValue = pickField(record, ISSUE_KEYS);
  const issueRaw = issueValue !== undefined ? String(issueValue) : undefined;
  const front = toNumberList(pickField(record, FRONT_KEYS));
  const back = toNumberList(pickField(record, BACK_KEYS));
  if (front.length === 0 && back.length === 0) {
    return null;
  }
  return buildResult(detectedType, issueRaw, front, back, fallbackType, allTypes);
}

// 注释：解析 JSON 格式二维码内容
// 时间：2026/12/30 16:00
// 作者：郭翰林
function parseFromJson(
  raw: string,
  fallbackType: LotteryTypeMeta,
  allTypes: LotteryTypeMeta[]
): ParsedTicketQr | null {
  try {
    const parsed = JSON.parse(raw) as unknown;
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      return null;
    }
    return parseFromRecord(parsed as Record<string, unknown>, fallbackType, allTypes);
  } catch (ignored) {
    return null;
  }
}

// 注释：解析 URL 查询参数格式二维码内容
// 时间：2026/12/30 16:00
// 作者：郭翰林
function parseFromUrl(
  raw: string,
  fallbackType: LotteryTypeMeta,
  allTypes: LotteryTypeMeta[]
): ParsedTicketQr | null {
  if (!/^https?:\/\//i.test(raw)) {
    return null;
  }
  try {
    const url = new URL(raw);
    const record: Record<string, unknown> = {};
    url.searchParams.forEach(function collect(value, key) {
      record[key] = value;
    });
    if (url.hash.indexOf('?') >= 0) {
      new URLSearchParams(url.hash.slice(url.hash.indexOf('?') + 1)).forEach(function collectHash(value, key) {
        if (record[key] === undefined) {
          record[key] = value;
        }
      });
    }
    return parseFromRecord(record, fallbackType, allTypes);
  } catch (ignored) {
    return null;
  }
}

// 注释：从原始文本中提取期号
// 时间：2026/12/30 16:00
// 作者：郭翰林
function extractIssueFromText(raw: string): { issue?: string; rest: string } {
  const issueMatch = raw.match(/(?:^|\D)(?:第\s*)?(20\d{5}|\d{5})\s*期?(?=\D|$)/);
  if (!issueMatch) {
    return { rest: raw };
  }
  const issueRaw = issueMatch[1];
  const normalized = normalizeIssue(issueRaw);
  return {
    issue: normalized,
    rest: raw.replace(issueRaw, ' '),
  };
}

// 注释：解析文本/纯数字格式二维码内容
// 时间：2026/12/30 16:00
// 作者：郭翰林
function parseFromText(
  raw: string,
  fallbackType: LotteryTypeMeta,
  allTypes: LotteryTypeMeta[]
): ParsedTicketQr | null {
  const detectedType = detectLotteryType(raw) || fallbackType.code;
  const meta = allTypes.find(function matchType(item) {
    return item.code === detectedType;
  }) || fallbackType;
  const issueInfo = extractIssueFromText(raw);
  const cleaned = issueInfo.rest.replace(/\d{4}[-/.]\d{1,2}[-/.]\d{1,2}/g, ' ');

  const frontLabelMatch = cleaned.match(/(?:红球|红|前区|前区号码|front)\s*[:：]?\s*([0-9\s,，、]+)/i);
  const backLabelMatch = cleaned.match(/(?:蓝球|蓝|后区|后区号码|back)\s*[:：]?\s*([0-9\s,，、]+)/i);
  if (frontLabelMatch || backLabelMatch) {
    const front = toNumberList(frontLabelMatch ? frontLabelMatch[1] : '');
    const back = toNumberList(backLabelMatch ? backLabelMatch[1] : '');
    return buildResult(detectedType, issueInfo.issue, front, back, fallbackType, allTypes);
  }

  const parts = cleaned.split(/[+|｜]/);
  if (parts.length === 2) {
    const front = toNumberList(parts[0]);
    const back = toNumberList(parts[1]);
    return buildResult(detectedType, issueInfo.issue, front, back, fallbackType, allTypes);
  }

  const packedDigits = cleaned.replace(/\D/g, '');
  if (packedDigits.length === (meta.frontCount + meta.backCount) * 2) {
    const front = toNumberList(packedDigits.slice(0, meta.frontCount * 2));
    const back = toNumberList(packedDigits.slice(meta.frontCount * 2));
    return buildResult(detectedType, issueInfo.issue, front, back, fallbackType, allTypes);
  }

  const looseNumbers = toNumberList(cleaned);
  return buildResult(detectedType, issueInfo.issue, looseNumbers, [], fallbackType, allTypes);
}

// 注释：解析彩票票据二维码内容为号码与期号
// 时间：2026/12/30 16:00
// 作者：郭翰林
export function parseTicketQrContent(
  raw: string,
  fallbackType: LotteryTypeMeta,
  allTypes: LotteryTypeMeta[]
): ParsedTicketQr | null {
  const text = (raw || '').trim();
  if (!text) {
    return null;
  }
  if (text.startsWith('{')) {
    const fromJson = parseFromJson(text, fallbackType, allTypes);
    if (fromJson) {
      return fromJson;
    }
  }
  const fromUrl = parseFromUrl(text, fallbackType, allTypes);
  if (fromUrl) {
    return fromUrl;
  }
  return parseFromText(text, fallbackType, allTypes);
}
