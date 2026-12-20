import {
  AlertCircle,
  ArrowRight,
  ChefHat,
  LoaderCircle,
  Star,
  X,
  type LucideIcon
} from "lucide-react";
import {
  useEffect,
  type ButtonHTMLAttributes,
  type InputHTMLAttributes,
  type ReactNode,
  type SelectHTMLAttributes,
  type TextareaHTMLAttributes
} from "react";
import { cn, OUTCOME_LABEL, STATUS_LABEL } from "../lib/utils";
import type { DishStatus, Tasting, VersionOutcome } from "../lib/api/types";
import { Link } from "react-router-dom";

export function SpoonMark({ className }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 48 48"
      className={cn("size-10", className)}
      fill="none"
      aria-hidden="true"
    >
      <path
        d="M29.5 6.5c-4.4 1.1-7.1 5.4-6.1 9.6.6 2.4 2 4.4 3.8 5.8L14.4 39.8a5.2 5.2 0 0 0 7.2 4.4l17.5-9.6a5.2 5.2 0 0 0 .5-8.9L29.9 18c2.8-2.7 3.4-7.2.7-10.1-.3-.5-.7-.9-1.1-1.4Z"
        stroke="currentColor"
        strokeWidth="3.2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M26.1 29.8c2.7-4.7 7-8 12.7-8.5-.8 4.8-5.7 9.6-12.7 8.5Z"
        fill="currentColor"
      />
    </svg>
  );
}

export function Brand({ compact = false }: { compact?: boolean }) {
  return (
    <Link to="/" className="inline-flex items-center gap-2.5 text-primary" aria-label="半勺首页">
      <SpoonMark className={compact ? "size-8" : "size-10"} />
      <span className="flex items-baseline gap-2">
        <span className="display-title text-2xl leading-none">半勺</span>
        {!compact && <span className="text-[11px] tracking-[0.18em] text-ink-muted">BANSHAO</span>}
      </span>
    </Link>
  );
}

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: "primary" | "secondary" | "ghost" | "danger";
  size?: "md" | "sm";
  loading?: boolean;
  icon?: LucideIcon;
}

export function Button({
  variant = "primary",
  size = "md",
  loading,
  icon: Icon,
  className,
  children,
  disabled,
  ...props
}: ButtonProps) {
  return (
    <button
      type="button"
      className={cn(
        "btn",
        `btn-${variant}`,
        size === "sm" && "btn-sm",
        className
      )}
      disabled={disabled || loading}
      {...props}
    >
      {loading ? <LoaderCircle className="size-4 animate-spin" /> : Icon && <Icon className="size-4" />}
      {children}
    </button>
  );
}

export function IconButton({
  label,
  className,
  children,
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement> & { label: string; children: ReactNode }) {
  return (
    <button
      type="button"
      aria-label={label}
      title={label}
      className={cn("btn btn-ghost btn-icon", className)}
      {...props}
    >
      {children}
    </button>
  );
}

export function Input({ className, ...props }: InputHTMLAttributes<HTMLInputElement>) {
  return <input className={cn("input-base", className)} {...props} />;
}

export function Textarea({ className, ...props }: TextareaHTMLAttributes<HTMLTextAreaElement>) {
  return <textarea className={cn("input-base", className)} {...props} />;
}

export function Select({ className, children, ...props }: SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <select className={cn("input-base appearance-none pr-9", className)} {...props}>
      {children}
    </select>
  );
}

export function StatusBadge({
  status
}: {
  status: DishStatus | VersionOutcome;
}) {
  const isOutcome = status in OUTCOME_LABEL;
  const label = isOutcome
    ? OUTCOME_LABEL[status as VersionOutcome]
    : STATUS_LABEL[status as DishStatus];
  const tone = isOutcome
    ? status === "failed"
      ? "bg-[#F2E8EC] text-[#7A4E5B]"
      : status === "success"
        ? "bg-[#E8F0E2] text-[#4F6B45]"
        : status === "partial"
          ? "bg-[#FBEBD3] text-[#8A4F0F]"
          : "bg-surface-muted text-ink-muted"
    : status === "signature"
      ? "bg-[#FBEBD3] text-[#8A4F0F]"
      : status === "experiment"
        ? "bg-[#FCE7DD] text-[#A84325]"
        : status === "remake"
          ? "bg-[#E8F0E2] text-[#4F6B45]"
          : "bg-[#EEE9E1] text-[#6F655A]";
  return (
    <span className={cn("inline-flex items-center rounded-full px-2.5 py-1 text-xs font-bold", tone)}>
      {isOutcome && status === "failed" ? "翻车" : label}
    </span>
  );
}

export function Stars({
  value,
  size = 16,
  onChange
}: {
  value: number;
  size?: number;
  onChange?: (value: number) => void;
}) {
  return (
    <span className="inline-flex items-center gap-0.5" aria-label={`${value} 星`}>
      {[1, 2, 3, 4, 5].map((number) =>
        onChange ? (
          <button
            key={number}
            type="button"
            onClick={() => onChange(number)}
            aria-label={`打 ${number} 星`}
            className={cn(
              "grid size-11 place-items-center rounded-full transition hover:bg-primary-soft",
              number <= value ? "text-accent" : "text-line"
            )}
          >
            <Star size={size + 6} fill={number <= value ? "currentColor" : "none"} strokeWidth={1.7} />
          </button>
        ) : (
          <Star
            key={number}
            size={size}
            className={number <= value ? "text-[#B7791F]" : "text-line"}
            fill={number <= value ? "currentColor" : "none"}
            strokeWidth={1.8}
          />
        )
      )}
    </span>
  );
}

export function Avatar({ nickname, className }: { nickname: string; className?: string }) {
  const initial = nickname.trim().slice(0, 1) || "勺";
  return (
    <span
      aria-label={nickname}
      title={nickname}
      className={cn(
        "grid size-9 shrink-0 place-items-center rounded-full border-2 border-surface bg-[#ead5bd] text-sm font-bold text-[#6f4524]",
        className
      )}
    >
      {initial}
    </span>
  );
}

export function PageIntro({
  eyebrow,
  title,
  description,
  action
}: {
  eyebrow?: string;
  title: string;
  description?: string;
  action?: ReactNode;
}) {
  return (
    <header className="mb-7 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
      <div>
        {eyebrow && <p className="eyebrow mb-2">{eyebrow}</p>}
        <h1 className="display-title text-[30px] text-ink sm:text-4xl">{title}</h1>
        {description && <p className="mt-2 max-w-2xl text-sm leading-relaxed text-ink-muted sm:text-base">{description}</p>}
      </div>
      {action && <div className="shrink-0">{action}</div>}
    </header>
  );
}

export function EmptyState({
  icon: Icon = ChefHat,
  title,
  description,
  action
}: {
  icon?: LucideIcon;
  title: string;
  description: string;
  action?: ReactNode;
}) {
  return (
    <div className="flex flex-col items-center justify-center rounded-[var(--radius-lg)] border border-dashed border-line bg-surface-muted/50 px-6 py-12 text-center">
      <div className="mb-4 grid size-14 place-items-center rounded-full bg-surface text-primary shadow-sm">
        <Icon className="size-6" />
      </div>
      <h3 className="display-title text-xl">{title}</h3>
      <p className="mt-2 max-w-sm text-sm leading-relaxed text-ink-muted">{description}</p>
      {action && <div className="mt-5">{action}</div>}
    </div>
  );
}

export function ErrorState({
  title = "这里暂时打不开",
  message,
  onRetry
}: {
  title?: string;
  message: string;
  onRetry?: () => void;
}) {
  return (
    <div className="card flex flex-col items-center px-6 py-12 text-center">
      <AlertCircle className="mb-3 size-8 text-danger" />
      <h2 className="display-title text-xl">{title}</h2>
      <p className="mt-2 text-sm text-ink-muted">{message}</p>
      {onRetry && (
        <Button variant="secondary" className="mt-5" onClick={onRetry}>
          再试一次
        </Button>
      )}
    </div>
  );
}

export function LoadingBlock({ lines = 3 }: { lines?: number }) {
  return (
    <div className="card space-y-3 p-6" aria-label="正在加载">
      <div className="skeleton h-7 w-2/5" />
      {Array.from({ length: lines }).map((_, index) => (
        <div key={index} className="skeleton h-4" style={{ width: `${92 - index * 14}%` }} />
      ))}
    </div>
  );
}

export function RatingPair({ tastings }: { tastings: Tasting[] }) {
  if (!tastings.length) return <span className="text-xs text-ink-muted">还没人试吃，等你来打分</span>;
  return (
    <div className="flex flex-wrap gap-2">
      {tastings.map((tasting) => (
        <div
          key={tasting.id}
          className="flex items-center gap-2 rounded-full border border-line bg-surface px-2.5 py-1.5 text-xs"
        >
          <Avatar nickname={tasting.nickname} className="size-6 text-[10px]" />
          <span className="font-semibold text-ink">{tasting.nickname}</span>
          <span className="flex items-center gap-0.5 font-bold text-[#8A4F0F]">
            <Star size={12} fill="currentColor" /> {tasting.score}
          </span>
        </div>
      ))}
    </div>
  );
}

export function ConfirmDialog({
  open,
  title,
  description,
  confirmLabel = "确认",
  danger = false,
  onConfirm,
  onClose
}: {
  open: boolean;
  title: string;
  description: string;
  confirmLabel?: string;
  danger?: boolean;
  onConfirm: () => void;
  onClose: () => void;
}) {
  useEffect(() => {
    if (!open) return;
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [open, onClose]);
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-[90] grid place-items-center bg-ink/35 p-4 backdrop-blur-[2px]" role="presentation" onMouseDown={onClose}>
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="confirm-title"
        className="card w-full max-w-sm p-6 shadow-[var(--shadow-float)]"
        onMouseDown={(event) => event.stopPropagation()}
      >
        <div className="mb-4 flex items-start justify-between gap-3">
          <h2 id="confirm-title" className="display-title text-xl">{title}</h2>
          <IconButton label="关闭" onClick={onClose}><X className="size-4" /></IconButton>
        </div>
        <p className="text-sm leading-relaxed text-ink-muted">{description}</p>
        <div className="mt-6 flex justify-end gap-2">
          <Button variant="secondary" onClick={onClose}>取消</Button>
          <Button variant={danger ? "danger" : "primary"} onClick={onConfirm}>{confirmLabel}</Button>
        </div>
      </div>
    </div>
  );
}

export function ArrowLink({ to, children }: { to: string; children: ReactNode }) {
  return (
    <Link to={to} className="inline-flex min-h-11 items-center gap-1 text-sm font-semibold text-primary hover:text-primary-hover">
      {children} <ArrowRight className="size-4" />
    </Link>
  );
}
