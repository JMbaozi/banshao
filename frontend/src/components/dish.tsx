import { ChefHat, Clock3, Flame, Soup } from "lucide-react";
import { Link } from "react-router-dom";
import type { DishCard as DishCardType } from "../lib/api/types";
import { EQUIPMENT_LABEL, fromNow } from "../lib/utils";
import { RatingPair, StatusBadge } from "./ui";

export function DishVisual({
  src,
  name,
  className = ""
}: {
  src: string | null;
  name: string;
  className?: string;
}) {
  if (src) {
    return (
      <img
        src={src}
        alt={`${name}的照片`}
        loading="lazy"
        decoding="async"
        className={`size-full object-cover ${className}`}
      />
    );
  }
  const warm = ["#F3D4BD", "#E8DDBE", "#DDE5CC", "#F1D9C8"];
  const tone = warm[name.length % warm.length];
  return (
    <div
      className={`relative grid size-full place-items-center overflow-hidden ${className}`}
      style={{ backgroundColor: tone }}
      role="img"
      aria-label={`${name}的默认封面`}
    >
      <span className="absolute -right-8 -top-8 size-32 rounded-full border-[18px] border-white/20" />
      <span className="absolute -bottom-10 -left-6 size-32 rounded-full bg-white/15" />
      <Soup className="size-14 text-[#7b4b32]/55" strokeWidth={1.15} />
    </div>
  );
}

export function DishCard({ dish }: { dish: DishCardType }) {
  const version = dish.current_version;
  return (
    <Link
      to={`/dishes/${dish.id}`}
      className="group card animate-rise overflow-hidden transition duration-200 hover:-translate-y-0.5 hover:shadow-[var(--shadow-float)]"
    >
      <div className="relative aspect-[4/3] overflow-hidden bg-surface-muted">
        <DishVisual
          src={dish.cover_url}
          name={dish.name}
          className="transition duration-300 group-hover:scale-[1.025]"
        />
        <div className="absolute left-3 top-3">
          <StatusBadge status={dish.status} />
        </div>
        {version && (
          <span className="absolute right-3 top-3 rounded-full bg-ink/75 px-2.5 py-1 font-mono text-[11px] font-bold text-white backdrop-blur-sm">
            v{version.version_no}
          </span>
        )}
      </div>
      <div className="p-4 sm:p-5">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0">
            <h3 className="display-title truncate text-xl text-ink">{dish.name}</h3>
            {version ? (
              <p className="mt-1.5 line-clamp-2 text-sm leading-relaxed text-ink-muted">
                {version.change_summary}
              </p>
            ) : (
              <p className="mt-1.5 text-sm text-ink-muted">还在脑子里，先记下想复刻的样子。</p>
            )}
          </div>
          {version && <StatusBadge status={version.outcome} />}
        </div>
        {version && (
          <div className="mt-4 flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-ink-muted">
            {version.time_minutes && (
              <span className="inline-flex items-center gap-1">
                <Clock3 className="size-3.5" /> {version.time_minutes} 分钟
              </span>
            )}
            {version.equipment[0] && (
              <span className="inline-flex items-center gap-1">
                <Flame className="size-3.5" /> {EQUIPMENT_LABEL[version.equipment[0]]}
              </span>
            )}
            <span className="inline-flex items-center gap-1">
              <ChefHat className="size-3.5" /> {dish.cook_count ? `做过 ${dish.cook_count} 次` : "还没开火"}
            </span>
          </div>
        )}
        <div className="mt-4 flex items-center justify-between gap-2 border-t border-line pt-3.5">
          <RatingPair tastings={version?.tastings ?? []} />
          <span className="shrink-0 text-[11px] text-ink-muted">{fromNow(dish.updated_at)}</span>
        </div>
      </div>
    </Link>
  );
}

export function CompactDishCard({ dish }: { dish: DishCardType }) {
  return (
    <Link
      to={`/dishes/${dish.id}`}
      className="group flex min-w-[260px] items-center gap-3 rounded-[var(--radius-md)] border border-line bg-surface p-3 transition hover:border-primary/40 hover:shadow-[var(--shadow-card)]"
    >
      <div className="size-16 shrink-0 overflow-hidden rounded-xl">
        <DishVisual src={dish.cover_url} name={dish.name} />
      </div>
      <div className="min-w-0 flex-1">
        <div className="flex items-center gap-2">
          <h3 className="truncate text-sm font-bold text-ink">{dish.name}</h3>
          {dish.current_version && (
            <span className="font-mono text-[10px] text-ink-muted">v{dish.current_version.version_no}</span>
          )}
        </div>
        <p className="mt-1 truncate text-xs text-ink-muted">
          {dish.current_version?.change_summary ?? "等第一次复刻"}
        </p>
      </div>
    </Link>
  );
}
