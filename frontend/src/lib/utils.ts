import { clsx, type ClassValue } from "clsx";
import { format, formatDistanceToNow } from "date-fns";
import { zhCN } from "date-fns/locale";
import { twMerge } from "tailwind-merge";

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatDate(value: string | null | undefined, pattern = "M月d日") {
  if (!value) return "还没有";
  return format(new Date(value), pattern, { locale: zhCN });
}

export function fromNow(value: string | null | undefined) {
  if (!value) return "还没做过";
  return formatDistanceToNow(new Date(value), { addSuffix: true, locale: zhCN });
}

export const STATUS_LABEL = {
  signature: "招牌",
  experiment: "实验中",
  remake: "待复刻",
  archived: "已归档"
} as const;

export const OUTCOME_LABEL = {
  untested: "还没试",
  success: "成功",
  partial: "还行",
  failed: "翻车"
} as const;

export const EQUIPMENT_LABEL = {
  stove: "灶台",
  microwave: "微波炉",
  oven: "烤箱",
  air_fryer: "空气炸锅",
  no_cook: "免开火",
  other: "其他"
} as const;

export function safeReturnTo(value: string | null): string {
  if (!value) return "/";
  if (!value.startsWith("/") || value.startsWith("//") || value.includes("\\")) return "/";
  try {
    const url = new URL(value, window.location.origin);
    return url.origin === window.location.origin ? `${url.pathname}${url.search}${url.hash}` : "/";
  } catch {
    return "/";
  }
}
