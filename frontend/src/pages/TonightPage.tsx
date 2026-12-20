import { useQuery } from "@tanstack/react-query";
import { ArrowRight, Check, RefreshCw, SlidersHorizontal, Sparkles, UtensilsCrossed } from "lucide-react";
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../app/auth";
import { DishVisual } from "../components/dish";
import { Button, EmptyState, ErrorState, LoadingBlock, PageIntro, StatusBadge } from "../components/ui";
import { api } from "../lib/api/client";
import type { Equipment, TonightResponse } from "../lib/api/types";

const equipmentOptions: { value: Equipment | ""; label: string }[] = [
  { value: "", label: "不限设备" },
  { value: "microwave", label: "微波炉" },
  { value: "stove", label: "灶台" },
  { value: "oven", label: "烤箱" },
  { value: "air_fryer", label: "空气炸锅" },
  { value: "no_cook", label: "免开火" },
  { value: "other", label: "其他" }
];

export function TonightPage() {
  const { activeSpace } = useAuth();
  const spaceId = activeSpace!.id;
  const navigate = useNavigate();
  const [equipment, setEquipment] = useState<Equipment | "">("");
  const [maxMinutes, setMaxMinutes] = useState<number | null>(null);
  const [includeExperiment, setIncludeExperiment] = useState(true);
  const [excluded, setExcluded] = useState<string[]>([]);
  const [round, setRound] = useState(0);
  const query = useQuery({
    queryKey: ["tonight", spaceId, equipment, maxMinutes, includeExperiment, excluded],
    queryFn: () => {
      const params = new URLSearchParams({
        count: "3",
        include_experiment: String(includeExperiment)
      });
      if (equipment) params.set("equipment", equipment);
      if (maxMinutes) params.set("max_minutes", String(maxMinutes));
      if (excluded.length) params.set("exclude", excluded.join(","));
      return api<TonightResponse>(`/spaces/${spaceId}/tonight?${params}`);
    },
    staleTime: 0
  });
  const reroll = () => {
    if (query.data?.items.length) {
      setExcluded((current) => [...new Set([...current, ...query.data.items.map((item) => item.dish.id)])]);
      setRound((value) => value + 1);
    }
  };
  const changeFilter = (action: () => void) => {
    action();
    setExcluded([]);
    setRound(0);
  };
  return (
    <div>
      <PageIntro
        eyebrow="今晚决策"
        title="今晚，就吃这一道？"
        description="只从你们的当前版本里挑。翻车的先不推荐，最近刚做过的也会往后站一站。"
      />
      <section className="card mb-6 p-4 sm:p-6">
        <div className="mb-3 flex items-center gap-2 text-sm font-bold"><SlidersHorizontal className="size-4 text-primary" /> 今天下厨的条件</div>
        <div className="flex flex-wrap gap-2">
          {equipmentOptions.map((option) => (
            <button key={option.value} type="button" onClick={() => changeFilter(() => setEquipment(option.value))} className={`chip ${equipment === option.value ? "chip-active" : ""}`} aria-pressed={equipment === option.value}>{option.label}</button>
          ))}
        </div>
        <div className="mt-4 flex flex-col gap-4 border-t border-line pt-4 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex flex-wrap gap-2">
            {[{ value: null, label: "多久都行" }, { value: 15, label: "15 分钟内" }, { value: 30, label: "30 分钟内" }, { value: 60, label: "1 小时内" }].map((option) => (
              <button key={String(option.value)} type="button" onClick={() => changeFilter(() => setMaxMinutes(option.value))} className={`chip min-h-9 px-3 text-xs ${maxMinutes === option.value ? "chip-active" : ""}`} aria-pressed={maxMinutes === option.value}>{option.label}</button>
            ))}
          </div>
          <label className="inline-flex min-h-10 items-center gap-2 text-sm text-ink-muted">
            <input type="checkbox" checked={includeExperiment} onChange={(event) => changeFilter(() => setIncludeExperiment(event.target.checked))} className="size-4 accent-[var(--color-primary)]" />
            也端上还在实验的菜
          </label>
        </div>
      </section>

      {query.isPending ? (
        <div className="grid gap-4 md:grid-cols-3"><LoadingBlock /><LoadingBlock /><LoadingBlock /></div>
      ) : query.isError ? (
        <ErrorState message="今晚的候选菜没有端出来，请稍后再试。" onRetry={() => query.refetch()} />
      ) : query.data.items.length ? (
        <>
          <div className="mb-4 flex items-center justify-between gap-3">
            <p className="text-sm text-ink-muted"><Sparkles className="mr-1.5 inline size-4 text-primary" />{round === 0 ? "第一轮推荐" : `换了一批 · 第 ${round + 1} 轮`}，今天先吃这些</p>
            <Button variant="secondary" size="sm" icon={RefreshCw} onClick={reroll} loading={query.isFetching}>换一批</Button>
          </div>
          <div className={`grid gap-4 ${query.data.items.length === 1 ? "max-w-xl" : query.data.items.length === 2 ? "md:grid-cols-2" : "md:grid-cols-3"}`}>
            {query.data.items.map((item, index) => (
              <article key={item.dish.id} className={`card animate-rise overflow-hidden ${index === 0 ? "ring-2 ring-primary/15" : ""}`} style={{ animationDelay: `${index * 60}ms` }}>
                <div className="relative aspect-[16/10] overflow-hidden">
                  <DishVisual src={item.dish.cover_url} name={item.dish.name} />
                  <div className="absolute left-3 top-3"><StatusBadge status={item.dish.status} /></div>
                  <span className="absolute right-3 top-3 rounded-full bg-surface/90 px-2.5 py-1 font-mono text-xs font-bold text-ink backdrop-blur">v{item.version_no}</span>
                </div>
                <div className="p-5">
                  {index === 0 && <span className="mb-2 inline-block rounded-full bg-[#fbe7bd] px-2.5 py-1 text-[11px] font-bold text-[#765015]">今晚优先考虑</span>}
                  <h2 className="display-title text-2xl">{item.dish.name}</h2>
                  <p className="mt-2 min-h-12 text-sm leading-relaxed text-ink-muted">{item.reason}</p>
                  <Button className="mt-5 w-full" icon={Check} onClick={() => navigate(`/dishes/${item.dish.id}?version_id=${item.version_id}&intent=tonight`)}>就它了 <ArrowRight className="size-4" /></Button>
                </div>
              </article>
            ))}
          </div>
          <div className="mt-5 rounded-[var(--radius-md)] bg-surface-muted px-4 py-3 text-center text-xs leading-relaxed text-ink-muted">选好之后，去菜品详情页点「我做好了」。首页的最近做过会记下这一顿。</div>
        </>
      ) : (
        <EmptyState icon={UtensilsCrossed} title="筛选有点严格" description="放宽设备或时间试试。要是还空着，说明还没有带成功版本的当前菜，先去记一笔吧。" action={<Button variant="secondary" onClick={() => changeFilter(() => { setEquipment(""); setMaxMinutes(null); setIncludeExperiment(true); })}>放宽条件</Button>} />
      )}
    </div>
  );
}
