import { useQuery } from "@tanstack/react-query";
import {
  ArrowRight,
  BookOpen,
  ChefHat,
  Clock3,
  FlaskConical,
  Plus,
  RotateCcw,
  Sparkles,
  UsersRound
} from "lucide-react";
import { Link } from "react-router-dom";
import { useAuth } from "../app/auth";
import { CompactDishCard } from "../components/dish";
import { ArrowLink, Avatar, EmptyState, ErrorState, LoadingBlock, PageIntro } from "../components/ui";
import { api } from "../lib/api/client";
import type { Overview } from "../lib/api/types";
import { formatDate, fromNow } from "../lib/utils";

export function HomePage() {
  const { activeSpace, data } = useAuth();
  const spaceId = activeSpace!.id;
  const query = useQuery({
    queryKey: ["overview", spaceId],
    queryFn: () => api<Overview>(`/spaces/${spaceId}/overview`),
    staleTime: 30_000
  });
  if (query.isPending) return <div className="space-y-5"><LoadingBlock /><div className="grid gap-4 md:grid-cols-3"><LoadingBlock lines={1} /><LoadingBlock lines={1} /><LoadingBlock lines={1} /></div></div>;
  if (query.isError) return <ErrorState message="首页暂时没有端上来，请稍后再试。" onRetry={() => query.refetch()} />;
  const overview = query.data;
  const hour = new Date().getHours();
  const greeting = hour < 11 ? "早上好" : hour < 17 ? "下午好" : "晚上好";
  const partnerMissing = overview.space.member_count < 2;
  return (
    <div className="space-y-9">
      <PageIntro
        eyebrow={greeting}
        title={`${data?.user.nickname}，今晚想吃点什么？`}
        description="菜单不是收藏夹，是帮你们决定下一顿的小纸条。"
        action={
          <div className="flex items-center gap-2 rounded-full border border-line bg-surface px-3 py-1.5 text-xs font-semibold text-ink-muted">
            <UsersRound className="size-4 text-herb" />
            {overview.space.member_count === 2 ? "两位成员都在" : "还差一位饭搭子"}
            <span className="flex -space-x-2">
              <Avatar nickname={data?.user.nickname ?? "我"} className="size-7 border-surface text-[10px]" />
              {!partnerMissing && <span className="grid size-7 place-items-center rounded-full border-2 border-surface bg-[#dbe6cf] text-[10px] font-bold text-herb">TA</span>}
            </span>
          </div>
        }
      />

      {partnerMissing && (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-[var(--radius-md)] border border-[#e7d6b4] bg-[#fff8e8] px-4 py-3 text-sm">
          <p><span className="font-bold text-[#7a541d]">另一个席位还空着。</span><span className="ml-1 text-ink-muted">发一枚邀请，让 TA 也来改半勺糖。</span></p>
          <Link to="/settings/space" className="inline-flex min-h-10 items-center gap-1 font-semibold text-primary">去邀请 <ArrowRight className="size-4" /></Link>
        </div>
      )}

      <section className="grid gap-4 md:grid-cols-[1.55fr_1fr]">
        <div className="relative min-h-[300px] overflow-hidden rounded-[28px] bg-primary p-6 text-white shadow-[0_14px_36px_rgba(180,67,37,0.22)] sm:p-8">
          <div className="absolute -right-16 -top-20 size-64 rounded-full border-[46px] border-white/10" />
          <div className="absolute -bottom-24 right-24 size-52 rounded-full bg-[#e4ae4b]/25" />
          <div className="relative z-10 flex h-full flex-col">
            <span className="mb-4 inline-flex w-fit items-center gap-1.5 rounded-full bg-white/15 px-3 py-1 text-xs font-semibold tracking-wide">
              <Sparkles className="size-3.5" /> 今晚决策
            </span>
            <h2 className="display-title max-w-md text-3xl leading-tight sm:text-[40px]">让菜单替你们<br />做个决定。</h2>
            <p className="mt-3 max-w-sm text-sm leading-relaxed text-white/80">按设备和时间筛一筛，从稳定发挥的菜里端出今晚这一道。</p>
            <div className="mt-auto flex flex-wrap gap-2 pt-7">
              <Link to="/tonight" className="btn bg-[#fff8e9] text-primary-hover hover:bg-white">帮我们选一道 <ArrowRight className="size-4" /></Link>
              <Link to="/menu" className="btn border border-white/30 text-white hover:bg-white/10">先看看菜单</Link>
            </div>
          </div>
        </div>
        <div className="card flex flex-col justify-between p-5 sm:p-6">
          <div>
            <div className="flex items-center justify-between">
              <span className="text-sm font-bold">我们的小菜单</span>
              <span className="font-display text-lg font-bold text-primary">{overview.space.name}</span>
            </div>
            <div className="mt-5 grid grid-cols-2 gap-x-4 gap-y-5">
              {[
                { label: "道菜", value: overview.counts.dishes },
                { label: "个版本", value: overview.counts.versions },
                { label: "次烹饪", value: overview.counts.cooked_this_month },
                { label: "个翻车记录", value: overview.counts.failed_versions }
              ].map((item) => (
                <div key={item.label}>
                  <p className="font-mono text-3xl font-bold tracking-tight text-ink">{item.value}</p>
                  <p className="mt-0.5 text-xs text-ink-muted">{item.label}</p>
                </div>
              ))}
            </div>
          </div>
          <div className="mt-6 border-t border-line pt-4">
            <p className="text-xs leading-relaxed text-ink-muted">版本越多，不是菜单越乱；是你们越来越知道，怎样做更好吃。</p>
          </div>
        </div>
      </section>

      <section className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        {[
          { to: "/dishes/new", icon: Plus, title: "记一笔", note: "把这一次的改动留下来", tone: "bg-primary-soft text-primary" },
          { to: "/menu?view=remake", icon: BookOpen, title: "待复刻", note: `${overview.want_to_remake.length} 道还在心里惦记`, tone: "bg-[#e8f0e2] text-herb" },
          { to: "/menu?view=failed", icon: FlaskConical, title: "翻车博物馆", note: `${overview.counts.failed_versions} 个配方值得复盘`, tone: "bg-[#f2e8ec] text-[#7a4e5b]" }
        ].map((item) => (
          <Link key={item.to} to={item.to} className="card group flex items-center gap-4 p-4 transition hover:-translate-y-0.5 hover:border-primary/30">
            <span className={`grid size-11 shrink-0 place-items-center rounded-2xl ${item.tone}`}><item.icon className="size-5" /></span>
            <span className="min-w-0 flex-1">
              <strong className="block text-sm text-ink">{item.title}</strong>
              <span className="mt-0.5 block truncate text-xs text-ink-muted">{item.note}</span>
            </span>
            <ArrowRight className="size-4 text-ink-muted transition group-hover:translate-x-0.5 group-hover:text-primary" />
          </Link>
        ))}
      </section>

      <section>
        <div className="mb-4 flex items-end justify-between">
          <div><p className="eyebrow mb-1">正在调整的味道</p><h2 className="section-title">正在实验</h2></div>
          <ArrowLink to="/menu?view=experiment">看全部</ArrowLink>
        </div>
        {overview.recent_experiments.length ? (
          <div className="-mx-5 flex gap-4 overflow-x-auto px-5 pb-3 sm:mx-0 sm:grid sm:grid-cols-2 sm:overflow-visible sm:px-0 lg:grid-cols-3">
            {overview.recent_experiments.map((dish) => {
              const current = dish.current_version;
              return (
                <Link key={dish.id} to={`/dishes/${dish.id}`} className="card min-w-[82%] p-5 transition hover:-translate-y-0.5 sm:min-w-0">
                  <div className="flex items-start justify-between gap-3">
                    <span className="grid size-10 place-items-center rounded-full bg-primary-soft text-primary"><FlaskConical className="size-4.5" /></span>
                    <span className="rounded-full bg-surface-muted px-2 py-1 font-mono text-[11px] font-bold text-ink-muted">v{current?.version_no}</span>
                  </div>
                  <h3 className="display-title mt-4 text-xl">{dish.name}</h3>
                  <p className="mt-1.5 line-clamp-2 min-h-10 text-sm leading-relaxed text-ink-muted">{current?.change_summary}</p>
                  <div className="mt-4 flex items-center justify-between border-t border-line pt-3 text-xs text-ink-muted">
                    <span className="inline-flex items-center gap-1"><Clock3 className="size-3.5" /> {current?.time_minutes ? `${current.time_minutes} 分钟` : "时间随缘"}</span>
                    <span>{fromNow(dish.updated_at)}</span>
                  </div>
                </Link>
              );
            })}
          </div>
        ) : (
          <EmptyState icon={FlaskConical} title="还没有正在调整的菜" description="先记下第一版。哪怕只是把糖减了半勺，也是一次值得留下的实验。" action={<Link to="/dishes/new" className="btn btn-primary"><Plus className="size-4" /> 记一笔</Link>} />
        )}
      </section>

      <section className="grid gap-5 lg:grid-cols-[1.15fr_.85fr]">
        <div className="card p-5 sm:p-6">
          <div className="mb-4 flex items-center justify-between"><h2 className="section-title">最近做过</h2><Link to="/menu" className="text-sm font-semibold text-primary">完整菜单</Link></div>
          {overview.recent_cook_logs.length ? (
            <div className="divide-y divide-line">
              {overview.recent_cook_logs.map((log) => (
                <Link key={log.id} to={`/dishes/${log.dish_id}`} className="flex items-center gap-3 py-3 first:pt-1 last:pb-0">
                  <span className="grid size-10 shrink-0 place-items-center rounded-full bg-surface-muted text-ink-muted"><ChefHat className="size-4.5" /></span>
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-bold text-ink">{log.dish_name} <span className="ml-1 font-mono text-[11px] font-medium text-ink-muted">v{log.version_no}</span></p>
                    <p className="mt-0.5 truncate text-xs text-ink-muted">{log.cooked_by.nickname} 做的 · {formatDate(log.cooked_at, "M月d日 HH:mm")}</p>
                  </div>
                  <RotateCcw className="size-4 text-line" />
                </Link>
              ))}
            </div>
          ) : (
            <p className="rounded-xl bg-surface-muted px-4 py-8 text-center text-sm text-ink-muted">还没开火记录。做好一道菜后，点一下「我做好了」。</p>
          )}
        </div>
        <div>
          <div className="mb-3 flex items-center justify-between"><h2 className="section-title text-xl">待复刻清单</h2><ArrowLink to="/menu?view=remake">看看</ArrowLink></div>
          {overview.want_to_remake.length ? (
            <div className="space-y-2.5">{overview.want_to_remake.slice(0, 3).map((dish) => <CompactDishCard key={dish.id} dish={dish} />)}</div>
          ) : (
            <div className="rounded-[var(--radius-lg)] border border-dashed border-line bg-surface-muted/50 p-6 text-sm text-ink-muted">还没有想复刻的菜。遇到嘴馋的新点子，先把它放进这里。</div>
          )}
        </div>
      </section>
    </div>
  );
}
