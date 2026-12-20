import { useInfiniteQuery } from "@tanstack/react-query";
import { BookOpen, FlaskConical, Plus, Search, SearchX, SlidersHorizontal } from "lucide-react";
import { useDeferredValue, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { useAuth } from "../app/auth";
import { DishCard, DishVisual } from "../components/dish";
import { Button, EmptyState, ErrorState, LoadingBlock, PageIntro, RatingPair, Select } from "../components/ui";
import { api } from "../lib/api/client";
import type { DishCard as DishCardType, FailedVersionItem, Page } from "../lib/api/types";
import { formatDate } from "../lib/utils";

const views = [
  { value: "all", label: "全部" },
  { value: "signature", label: "招牌" },
  { value: "experiment", label: "实验中" },
  { value: "remake", label: "待复刻" },
  { value: "failed", label: "翻车博物馆" }
] as const;

export function MenuPage() {
  const { activeSpace } = useAuth();
  const spaceId = activeSpace!.id;
  const [searchParams, setSearchParams] = useSearchParams();
  const view = searchParams.get("view") ?? "all";
  const [search, setSearch] = useState("");
  const deferredSearch = useDeferredValue(search.trim());
  const [equipment, setEquipment] = useState("");
  const [maxMinutes, setMaxMinutes] = useState("");
  const [sort, setSort] = useState("recent");
  const isFailed = view === "failed";
  const dishesQuery = useInfiniteQuery({
    queryKey: ["dishes", spaceId, view, deferredSearch, equipment, maxMinutes, sort],
    queryFn: ({ pageParam }) => {
      const params = new URLSearchParams({ page: String(pageParam), page_size: "12", sort });
      if (view !== "all") params.set("status", view);
      if (deferredSearch) params.set("q", deferredSearch);
      if (equipment) params.set("equipment", equipment);
      if (maxMinutes) params.set("max_minutes", maxMinutes);
      return api<Page<DishCardType>>(`/spaces/${spaceId}/dishes?${params}`);
    },
    initialPageParam: 1,
    getNextPageParam: (last) => last.page * last.page_size < last.total ? last.page + 1 : undefined,
    enabled: !isFailed,
    staleTime: 10_000
  });
  const failedQuery = useInfiniteQuery({
    queryKey: ["failed-versions", spaceId],
    queryFn: ({ pageParam }) => api<Page<FailedVersionItem>>(`/spaces/${spaceId}/failed-versions?page=${pageParam}&page_size=12`),
    initialPageParam: 1,
    getNextPageParam: (last) => last.page * last.page_size < last.total ? last.page + 1 : undefined,
    enabled: isFailed,
    staleTime: 10_000
  });
  const activeQuery = isFailed ? failedQuery : dishesQuery;
  const dishes = dishesQuery.data?.pages.flatMap((page) => page.items) ?? [];
  const failed = failedQuery.data?.pages.flatMap((page) => page.items) ?? [];
  const total = activeQuery.data?.pages[0]?.total ?? 0;

  return (
    <div>
      <PageIntro
        eyebrow={isFailed ? "翻车也算配方" : "两个人的私房菜单"}
        title={isFailed ? "翻车博物馆" : "我们的菜单"}
        description={isFailed ? "把原因记下来，下次少走一勺弯路。失败是版本的结果，不是这道菜的结局。" : "不是菜谱仓库。这里只留下你们真正做过、改过、想再做一次的味道。"}
        action={<Link to="/dishes/new" className="btn btn-primary"><Plus className="size-4" /> 记一笔</Link>}
      />
      <div className="card mb-6 p-4 sm:p-5">
        <div className="-mx-1 flex gap-2 overflow-x-auto px-1 pb-2">
          {views.map((item) => (
            <button
              key={item.value}
              type="button"
              onClick={() => {
                if (item.value === "all") setSearchParams({});
                else setSearchParams({ view: item.value });
              }}
              className={`chip shrink-0 ${view === item.value ? "chip-active" : ""}`}
              aria-pressed={view === item.value}
            >
              {item.value === "failed" && <FlaskConical className="size-3.5" />}
              {item.label}
            </button>
          ))}
        </div>
        {!isFailed && (
          <div className="mt-4 grid gap-3 border-t border-line pt-4 md:grid-cols-[1fr_170px_160px_150px]">
            <label className="relative">
              <span className="sr-only">搜索菜名、标签、来源或食材</span>
              <Search className="pointer-events-none absolute left-3.5 top-1/2 size-4 -translate-y-1/2 text-ink-muted" />
              <input value={search} onChange={(event) => setSearch(event.target.value)} className="input-base pl-10" placeholder="搜菜名、食材、来源或标签…" maxLength={60} />
            </label>
            <label>
              <span className="sr-only">设备</span>
              <Select value={equipment} onChange={(event) => setEquipment(event.target.value)}>
                <option value="">什么设备都行</option>
                <option value="stove">灶台</option>
                <option value="microwave">微波炉</option>
                <option value="oven">烤箱</option>
                <option value="air_fryer">空气炸锅</option>
                <option value="no_cook">免开火</option>
                <option value="other">其他</option>
              </Select>
            </label>
            <label>
              <span className="sr-only">最大耗时</span>
              <Select value={maxMinutes} onChange={(event) => setMaxMinutes(event.target.value)}>
                <option value="">不限耗时</option>
                <option value="15">15 分钟内</option>
                <option value="30">30 分钟内</option>
                <option value="60">1 小时内</option>
                <option value="120">2 小时内</option>
              </Select>
            </label>
            <label>
              <span className="sr-only">排序</span>
              <Select value={sort} onChange={(event) => setSort(event.target.value)}>
                <option value="recent">最近更新</option>
                <option value="rating">评分最高</option>
                <option value="most_cooked">做得最多</option>
                <option value="name">按菜名</option>
              </Select>
            </label>
          </div>
        )}
      </div>

      {activeQuery.isPending ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">{[1, 2, 3, 4, 5, 6].map((item) => <LoadingBlock key={item} lines={2} />)}</div>
      ) : activeQuery.isError ? (
        <ErrorState message="菜单暂时没有端上来，请稍后再试。" onRetry={() => activeQuery.refetch()} />
      ) : isFailed ? (
        failed.length ? (
          <>
            <div className="mb-4 flex items-center gap-2 text-sm text-ink-muted"><FlaskConical className="size-4" /> 共留下 {total} 个翻车版本</div>
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {failed.map((item) => (
                <Link key={item.id} to={`/dishes/${item.dish_id}?version_id=${item.id}`} className="card group overflow-hidden transition hover:-translate-y-0.5 hover:shadow-[var(--shadow-float)]">
                  <div className="relative aspect-[16/9] overflow-hidden"><DishVisual src={item.cover_url} name={item.dish_name} className="transition duration-300 group-hover:scale-[1.025]" /><span className="absolute left-3 top-3 rounded-full bg-[#f2e8ec] px-2.5 py-1 text-xs font-bold text-[#7a4e5b]">翻车版本</span><span className="absolute right-3 top-3 rounded-full bg-ink/75 px-2.5 py-1 font-mono text-[11px] font-bold text-white">v{item.version_no}</span></div>
                  <div className="p-5">
                    <div className="flex items-start justify-between gap-2"><h2 className="display-title text-xl">{item.dish_name}</h2><span className="shrink-0 text-xs text-ink-muted">{formatDate(item.created_at)}</span></div>
                    <p className="mt-3 rounded-xl bg-[#faf1f3] px-3.5 py-3 text-sm leading-relaxed text-[#69434e]"><strong className="mr-1">复盘：</strong>{item.result_note || "还没写原因，下次做之前补一句。"}</p>
                    <p className="mt-3 line-clamp-2 text-xs leading-relaxed text-ink-muted">{item.change_summary}</p>
                    <div className="mt-4 border-t border-line pt-3"><RatingPair tastings={item.tastings} /></div>
                  </div>
                </Link>
              ))}
            </div>
          </>
        ) : (
          <EmptyState icon={FlaskConical} title="博物馆还是空的" description="这不是坏事。如果哪一版翻了车，也请把它留下来——失败的那一版同样属于你们。" />
        )
      ) : dishes.length ? (
        <>
          <div className="mb-4 flex items-center justify-between text-sm text-ink-muted"><span>找到 {total} 道菜</span><span className="inline-flex items-center gap-1.5"><SlidersHorizontal className="size-3.5" /> 评分始终分开显示，不做平均</span></div>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">{dishes.map((dish) => <DishCard key={dish.id} dish={dish} />)}</div>
        </>
      ) : (
        <EmptyState icon={deferredSearch || equipment || maxMinutes ? SearchX : BookOpen} title={deferredSearch || equipment || maxMinutes ? "筛选有点严格" : "菜单还是空的"} description={deferredSearch || equipment || maxMinutes ? "放宽设备或时间试试，也可以换一个关键词。" : "先做一道，哪怕只是微波炉蛋糕。记下第一版，这里就有你们的味道了。"} action={<Link to="/dishes/new" className="btn btn-primary"><Plus className="size-4" /> 记一笔</Link>} />
      )}
      {activeQuery.hasNextPage && (
        <div className="mt-7 flex justify-center">
          <Button variant="secondary" loading={activeQuery.isFetchingNextPage} onClick={() => activeQuery.fetchNextPage()}>再端几道上来</Button>
        </div>
      )}
    </div>
  );
}
