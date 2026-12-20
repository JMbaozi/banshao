import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
  Archive,
  ArrowLeft,
  Check,
  ChefHat,
  Clock3,
  ExternalLink,
  FlaskConical,
  History,
  Pencil,
  Plus,
  RotateCcw,
  Star,
  UsersRound
} from "lucide-react";
import { useState } from "react";
import { Link, useParams, useSearchParams } from "react-router-dom";
import { useAuth } from "../app/auth";
import { useToast } from "../app/toast";
import { DishVisual } from "../components/dish";
import {
  Avatar,
  Button,
  ConfirmDialog,
  EmptyState,
  ErrorState,
  LoadingBlock,
  Stars,
  StatusBadge,
  Textarea
} from "../components/ui";
import { api, ApiError } from "../lib/api/client";
import type { DishDetail, Tasting, VersionDetail, VersionSummary } from "../lib/api/types";
import { EQUIPMENT_LABEL, formatDate, fromNow } from "../lib/utils";

interface TastingValues {
  score: number;
  would_repeat: boolean | null;
  note: string | null;
}

function TastingEditor({
  version,
  dishId,
  spaceId,
  nickname
}: {
  version: VersionDetail;
  dishId: string;
  spaceId: string;
  nickname: string;
}) {
  const existing = version.tastings.find((item) => item.is_me);
  const [score, setScore] = useState(existing?.score ?? 0);
  const [repeat, setRepeat] = useState<boolean | null>(existing?.would_repeat ?? null);
  const [note, setNote] = useState(existing?.note ?? "");
  const [error, setError] = useState("");
  const queryClient = useQueryClient();
  const { showToast } = useToast();
  const mutation = useMutation({
    mutationFn: (values: TastingValues) =>
      api<Tasting>(`/versions/${version.id}/tastings/me`, {
        method: "PUT",
        body: JSON.stringify(values)
      }),
    onMutate: async (values) => {
      await queryClient.cancelQueries({ queryKey: ["dish", spaceId, dishId] });
      const previous = queryClient.getQueriesData<DishDetail>({
        queryKey: ["dish", spaceId, dishId]
      });
      for (const [key, data] of previous) {
        if (!data || data.selected_version?.id !== version.id) continue;
        const optimistic: Tasting = {
          id: existing?.id ?? `optimistic-${version.id}-${values.score}`,
          version_id: version.id,
          user_id: existing?.user_id ?? "me",
          nickname,
          score: values.score,
          would_repeat: values.would_repeat,
          note: values.note,
          is_me: true,
          updated_at: new Date().toISOString()
        };
        const rest = data.selected_version.tastings.filter((item) => !item.is_me);
        queryClient.setQueryData(key, {
          ...data,
          selected_version: {
            ...data.selected_version,
            tastings: [...rest, optimistic]
          },
          versions: data.versions.map((item) =>
            item.id === version.id
              ? { ...item, tastings: [...rest, optimistic] }
              : item
          )
        });
      }
      return { previous };
    },
    onError: (caught, _values, context) => {
      for (const [key, data] of context?.previous ?? []) queryClient.setQueryData(key, data);
      showToast(caught instanceof ApiError ? caught.message : "评分没有保存，请再试一次。", "error");
    },
    onSuccess: () => {
      setError("");
      showToast("这次的味道，已经认真记下了。");
      void queryClient.invalidateQueries({ queryKey: ["overview", spaceId] });
      void queryClient.invalidateQueries({ queryKey: ["tonight", spaceId] });
      void queryClient.invalidateQueries({ queryKey: ["dish", spaceId, dishId] });
    }
  });
  const save = () => {
    if (!score) {
      setError("先选一个分数，再说愿不愿意再做。");
      return;
    }
    mutation.mutate({ score, would_repeat: repeat, note: note.trim() || null });
  };
  return (
    <div className="rounded-[var(--radius-md)] bg-[#fbf5e9] p-4 sm:p-5">
      <div className="flex items-center gap-2">
        <Avatar nickname={nickname} className="size-8 text-xs" />
        <div>
          <p className="text-sm font-bold">我这一票</p>
          <p className="text-[11px] text-ink-muted">只代表你，不替对方平均</p>
        </div>
      </div>
      <div className="mt-4 flex flex-wrap items-center gap-x-3 gap-y-2">
        <span className="text-sm text-ink-muted">这一版几分？</span>
        <Stars value={score} onChange={(value) => { setScore(value); setError(""); }} size={17} />
        {score > 0 && <span className="text-sm font-bold text-[#8a4f0f]">{["", "翻车", "将就", "还能吃", "不错", "招牌"][score]}</span>}
      </div>
      <div className="mt-3 flex flex-wrap items-center gap-2">
        <span className="text-sm text-ink-muted">还愿意再做吗？</span>
        <button type="button" onClick={() => setRepeat(true)} className={`chip min-h-9 px-3 text-xs ${repeat === true ? "chip-active" : ""}`}><Check className="size-3.5" /> 愿意</button>
        <button type="button" onClick={() => setRepeat(false)} className={`chip min-h-9 px-3 text-xs ${repeat === false ? "chip-active" : ""}`}>先不要了</button>
      </div>
      <Textarea value={note} onChange={(event) => setNote(event.target.value)} placeholder="哪里刚好，哪里还差一点？（可不填）" maxLength={500} className="mt-3 min-h-20 bg-surface" aria-label="我的试吃备注" />
      {error && <p className="field-error">{error}</p>}
      <div className="mt-3 flex items-center justify-between gap-3">
        <span className="text-[11px] text-ink-muted">{existing ? `上次记录于 ${fromNow(existing.updated_at)}` : "还没打过分，不急，吃过再说。"}</span>
        <Button size="sm" loading={mutation.isPending} onClick={save}>{existing ? "更新评分" : "记下评分"}</Button>
      </div>
    </div>
  );
}

function VersionContent({
  version,
  dish,
  spaceId,
  nickname
}: {
  version: VersionDetail;
  dish: DishDetail;
  spaceId: string;
  nickname: string;
}) {
  return (
    <div className="space-y-5">
      <section className="card overflow-hidden">
        <div className="border-b border-line px-5 py-5 sm:px-7 sm:py-6">
          <div className="flex flex-wrap items-center gap-2">
            <span className="rounded-full bg-ink px-3 py-1 font-mono text-xs font-bold text-white">v{version.version_no}</span>
            {version.version_title && <span className="text-sm font-bold text-ink">{version.version_title}</span>}
            <StatusBadge status={version.outcome} />
            {version.based_on_version_id && <span className="text-xs text-ink-muted">基于前一版改良</span>}
          </div>
          <div className="mt-5">
            <p className="eyebrow mb-2">这一次改了什么</p>
            <p className="display-title text-2xl leading-relaxed text-ink sm:text-[28px]">{version.change_summary}</p>
          </div>
          {(version.result_note || version.next_change) && (
            <div className="mt-5 grid gap-3 sm:grid-cols-2">
              {version.result_note && <div className="rounded-[var(--radius-md)] bg-surface-muted p-4"><p className="mb-1 text-xs font-bold tracking-wide text-ink-muted">这次的结果</p><p className="text-sm leading-relaxed">{version.result_note}</p></div>}
              {version.next_change && <div className="rounded-[var(--radius-md)] bg-[#fff3df] p-4"><p className="mb-1 text-xs font-bold tracking-wide text-[#8a5a18]">下次想改</p><p className="text-sm leading-relaxed text-[#5e421f]">{version.next_change}</p></div>}
            </div>
          )}
          <div className="mt-5 flex flex-wrap gap-2 text-xs text-ink-muted">
            {version.time_minutes && <span className="inline-flex items-center gap-1.5 rounded-full border border-line px-3 py-1.5"><Clock3 className="size-3.5" /> {version.time_minutes} 分钟</span>}
            {version.servings && <span className="rounded-full border border-line px-3 py-1.5">{version.servings} 人份</span>}
            {version.equipment.map((equipment) => <span key={equipment} className="rounded-full border border-line px-3 py-1.5">{EQUIPMENT_LABEL[equipment]}</span>)}
            {version.source_name && <span className="rounded-full border border-line px-3 py-1.5">{version.source_type === "adapted" ? "改编自" : "来源"}：{version.source_url ? <a href={version.source_url} target="_blank" rel="noreferrer" className="inline-flex items-center gap-1 font-semibold text-primary">{version.source_name}<ExternalLink className="size-3" /></a> : version.source_name}</span>}
          </div>
        </div>
        {version.media.length > 0 && (
          <div className={`grid gap-1 bg-line ${version.media.length === 1 ? "grid-cols-1" : "grid-cols-2"}`}>
            {version.media.map((media, index) => <img key={media.id} src={media.url} alt={`${dish.name} v${version.version_no} 成品图 ${index + 1}`} loading="lazy" className={`w-full object-cover ${version.media.length === 1 ? "max-h-[520px]" : "aspect-square"}`} />)}
          </div>
        )}
      </section>

      {(version.ingredients.length > 0 || version.steps.length > 0 || version.equipment_params.length > 0) && (
        <section className="grid gap-5 xl:grid-cols-[.75fr_1.25fr]">
          <div className="card p-5 sm:p-6">
            <h2 className="display-title text-xl">食材与设备</h2>
            {version.ingredients.length > 0 ? (
              <dl className="mt-4 divide-y divide-line">
                {version.ingredients.map((ingredient, index) => (
                  <div key={`${ingredient.name}-${index}`} className="grid grid-cols-[1fr_auto] gap-3 py-2.5 text-sm">
                    <dt className="font-medium text-ink">{ingredient.name}{ingredient.note && <span className="ml-1.5 text-xs font-normal text-ink-muted">（{ingredient.note}）</span>}</dt>
                    <dd className="font-mono text-ink-muted">{[ingredient.amount, ingredient.unit].filter(Boolean).join(" ") || "适量"}</dd>
                  </div>
                ))}
              </dl>
            ) : <p className="mt-4 text-sm text-ink-muted">这次没有展开写食材，先记下关键改动就很好。</p>}
            {version.equipment_params.length > 0 && (
              <div className="mt-5 border-t border-line pt-4">
                <p className="mb-2 text-xs font-bold uppercase tracking-wide text-ink-muted">设备参数</p>
                {version.equipment_params.map((param) => <p key={param.equipment} className="mt-1.5 text-sm leading-relaxed"><strong>{EQUIPMENT_LABEL[param.equipment]}：</strong>{param.setting}</p>)}
              </div>
            )}
          </div>
          <div className="card p-5 sm:p-6">
            <h2 className="display-title text-xl">步骤</h2>
            {version.steps.length > 0 ? (
              <ol className="mt-4 space-y-4">
                {version.steps.map((step, index) => (
                  <li key={index} className="grid grid-cols-[32px_1fr] gap-3">
                    <span className="grid size-8 place-items-center rounded-full bg-primary-soft font-mono text-xs font-bold text-primary">{index + 1}</span>
                    <div>
                      <p className="text-sm leading-7">{step.text}</p>
                      {step.duration_min !== null && step.duration_min !== undefined && <span className="mt-1 inline-flex items-center gap-1 text-xs text-ink-muted"><Clock3 className="size-3.5" /> 约 {step.duration_min} 分钟</span>}
                      {step.tip && <p className="mt-1.5 rounded-lg bg-[#fff5df] px-3 py-2 text-xs leading-relaxed text-[#725121]">小提示：{step.tip}</p>}
                    </div>
                  </li>
                ))}
              </ol>
            ) : <p className="mt-4 text-sm text-ink-muted">还没有写步骤。下次再做时，可以顺手补上。</p>}
          </div>
        </section>
      )}

      <section className="card p-5 sm:p-6">
        <div className="mb-4 flex items-center gap-2"><UsersRound className="size-5 text-primary" /><h2 className="display-title text-xl">两个人的试吃</h2></div>
        <div className="grid gap-3 sm:grid-cols-2">
          {version.tastings.length === 0 && <div className="rounded-[var(--radius-md)] border border-dashed border-line p-5 text-center text-sm text-ink-muted sm:col-span-2">还没人试吃。第一口的感觉最诚实，先记下来吧。</div>}
          {version.tastings.map((tasting) => (
            <article key={tasting.id} className="rounded-[var(--radius-md)] border border-line bg-surface p-4">
              <div className="flex items-center justify-between gap-2"><span className="flex items-center gap-2 text-sm font-bold"><Avatar nickname={tasting.nickname} className="size-7 text-[10px]" />{tasting.nickname}{tasting.is_me ? "（我）" : ""}</span><span className="flex items-center gap-0.5 text-sm font-bold text-[#8a4f0f]"><Star className="size-3.5" fill="currentColor" />{tasting.score}</span></div>
              <p className="mt-3 min-h-10 text-sm leading-relaxed text-ink-muted">{tasting.note || "没写备注，分数就是态度。"}</p>
              {tasting.would_repeat !== null && <p className="mt-3 text-xs font-semibold text-herb">{tasting.would_repeat ? "还愿意再做" : "暂时不想重做"}</p>}
            </article>
          ))}
        </div>
        {dish.status !== "archived" && <div className="mt-4"><TastingEditor key={`${version.id}-${existingSignature(version)}`} version={version} dishId={dish.id} spaceId={spaceId} nickname={nickname} /></div>}
      </section>
    </div>
  );
}

function existingSignature(version: VersionDetail) {
  const own = version.tastings.find((item) => item.is_me);
  return own ? `${own.updated_at}-${own.score}` : "new";
}

function TimelineItem({ version, active, current, onSelect }: { version: VersionSummary; active: boolean; current: boolean; onSelect: () => void }) {
  return (
    <button type="button" onClick={onSelect} className={`relative w-full rounded-[var(--radius-md)] border p-3.5 text-left transition ${active ? "border-primary bg-primary-soft/60" : "border-transparent hover:border-line hover:bg-surface-muted"}`}>
      <span className={`absolute -left-[21px] top-5 size-3 rounded-full border-2 border-surface ${active ? "bg-primary" : "bg-line"}`} />
      <div className="flex items-center justify-between gap-2">
        <span className="font-mono text-xs font-bold text-ink">v{version.version_no}{version.version_title ? ` · ${version.version_title}` : ""}</span>
        <StatusBadge status={version.outcome} />
      </div>
      <p className="mt-1.5 line-clamp-2 text-xs leading-relaxed text-ink-muted">{version.change_summary}</p>
      <div className="mt-2 flex items-center justify-between text-[11px] text-ink-muted"><span>{formatDate(version.created_at)}</span>{current && <span className="font-bold text-primary">当前版本</span>}</div>
    </button>
  );
}

export function DishDetailPage() {
  const { dishId = "" } = useParams();
  const { activeSpace, data } = useAuth();
  const spaceId = activeSpace!.id;
  const [searchParams, setSearchParams] = useSearchParams();
  const selectedId = searchParams.get("version_id");
  const intent = searchParams.get("intent");
  const queryClient = useQueryClient();
  const { showToast } = useToast();
  const [archiveOpen, setArchiveOpen] = useState(false);
  const [cookNote, setCookNote] = useState("");
  const query = useQuery({
    queryKey: ["dish", spaceId, dishId, selectedId],
    queryFn: () => api<DishDetail>(`/dishes/${dishId}${selectedId ? `?version_id=${selectedId}` : ""}`),
    staleTime: 30_000
  });
  const invalidate = () => {
    for (const key of [["dish", spaceId, dishId], ["overview", spaceId], ["dishes", spaceId], ["tonight", spaceId]]) {
      void queryClient.invalidateQueries({ queryKey: key });
    }
  };
  const setCurrent = useMutation({
    mutationFn: () => api(`/dishes/${dishId}/current-version`, { method: "POST", body: JSON.stringify({ version_id: query.data?.selected_version?.id, revision: query.data?.revision }) }),
    onSuccess: () => { showToast("已经换成当前版本，旧版本仍然留在时间里。"); invalidate(); },
    onError: (caught) => showToast(caught instanceof ApiError ? caught.message : "切换没有成功。", "error")
  });
  const cook = useMutation({
    mutationFn: () => api(`/versions/${query.data?.selected_version?.id}/cook-logs`, { method: "POST", body: JSON.stringify({ note: cookNote.trim() || null }) }),
    onSuccess: () => { setCookNote(""); showToast("记下了。这一顿已经存进最近做过。"); invalidate(); },
    onError: (caught) => showToast(caught instanceof ApiError ? caught.message : "烹饪记录没有保存。", "error")
  });
  const statusChange = useMutation({
    mutationFn: (status: "archived" | "experiment") => api(`/dishes/${dishId}`, { method: "PATCH", body: JSON.stringify({ status, revision: query.data?.revision }) }),
    onSuccess: (_data, status) => { setArchiveOpen(false); showToast(status === "archived" ? "已收进归档，需要时可以恢复。" : "这道菜已经回到菜单。"); invalidate(); },
    onError: (caught) => showToast(caught instanceof ApiError ? caught.message : "操作没有成功。", "error")
  });
  if (query.isPending) return <div className="space-y-5"><LoadingBlock lines={2} /><div className="grid gap-5 lg:grid-cols-[1fr_340px]"><LoadingBlock lines={6} /><LoadingBlock lines={5} /></div></div>;
  if (query.isError) {
    const notFound = query.error instanceof ApiError && query.error.status === 404;
    return <ErrorState title={notFound ? "找不到这道菜" : "这道菜暂时打不开"} message={notFound ? "它可能不在这间厨房里，或者已经被删除。" : "请稍后再试一次。"} onRetry={notFound ? undefined : () => query.refetch()} />;
  }
  const dish = query.data;
  const selected = dish.selected_version;
  const isCurrent = Boolean(selected && selected.id === dish.current_version?.id);
  const selectVersion = (id: string) => {
    const next = new URLSearchParams(searchParams);
    next.set("version_id", id);
    next.delete("intent");
    setSearchParams(next);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };
  return (
    <div>
      <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
        <Link to="/menu" className="inline-flex min-h-11 items-center gap-1.5 text-sm font-semibold text-ink-muted hover:text-primary"><ArrowLeft className="size-4" /> 回到菜单</Link>
        {dish.status !== "archived" && (
          <div className="flex flex-wrap gap-2">
            <Button variant="secondary" size="sm" icon={Archive} onClick={() => setArchiveOpen(true)}>归档</Button>
            {selected && <Link to={`/dishes/${dish.id}/versions/${selected.id}/edit`} className="btn btn-secondary btn-sm"><Pencil className="size-3.5" /> 编辑 v{selected.version_no}</Link>}
            <Link to={`/dishes/${dish.id}/versions/new${selected ? `?from=${selected.id}` : ""}`} className="btn btn-primary btn-sm"><Plus className="size-4" /> 基于这版改良</Link>
          </div>
        )}
      </div>
      {dish.status === "archived" && (
        <div className="mb-5 flex flex-wrap items-center justify-between gap-3 rounded-[var(--radius-md)] border border-line bg-surface-muted px-4 py-3 text-sm"><span>这道菜现在收在归档里，不参与普通菜单和今晚推荐。</span><Button size="sm" variant="secondary" icon={RotateCcw} loading={statusChange.isPending} onClick={() => statusChange.mutate("experiment")}>恢复到实验菜单</Button></div>
      )}
      {intent === "tonight" && selected && (
        <div className="mb-5 flex items-center gap-3 rounded-[var(--radius-md)] border border-[#e7d6b4] bg-[#fff8e8] px-4 py-3 text-sm text-[#6f4d1c]"><Star className="size-4 shrink-0" fill="currentColor" /> 今晚就它了。做完后，在下方点一下「我做好了」，把这一顿也留下来。</div>
      )}
      <section className="card relative mb-7 overflow-hidden">
        <div className="grid md:grid-cols-[.9fr_1.1fr]">
          <div className="relative min-h-[260px] md:min-h-[350px]"><DishVisual src={dish.cover_url} name={dish.name} /><div className="absolute left-4 top-4"><StatusBadge status={dish.status} /></div></div>
          <div className="flex flex-col justify-center p-6 sm:p-8">
            <p className="eyebrow mb-2">我们的版本菜</p>
            <h1 className="display-title text-3xl sm:text-[40px]">{dish.name}</h1>
            <div className="mt-3 flex flex-wrap gap-1.5">{dish.tags.map((tag) => <span key={tag} className="rounded-full bg-surface-muted px-2.5 py-1 text-xs font-medium text-ink-muted">#{tag}</span>)}</div>
            {dish.current_version ? (
              <div className="mt-5 rounded-[var(--radius-md)] bg-[#fbf5e9] p-4">
                <div className="flex items-center justify-between gap-2 text-xs text-ink-muted"><span>当前是 <strong className="font-mono text-ink">v{dish.current_version.version_no}</strong></span><StatusBadge status={dish.current_version.outcome} /></div>
                <p className="mt-2 text-sm leading-relaxed">{dish.current_version.change_summary}</p>
              </div>
            ) : <p className="mt-5 text-sm leading-relaxed text-ink-muted">这道菜还在脑子里，先记下想复刻的样子。</p>}
            <div className="mt-5 flex flex-wrap gap-x-5 gap-y-2 text-xs text-ink-muted">
              <span className="inline-flex items-center gap-1.5"><ChefHat className="size-4" /> {dish.cook_count ? `做过 ${dish.cook_count} 次 · ${fromNow(dish.last_cooked_at)}` : "还没开火做过"}</span>
              <span className="inline-flex items-center gap-1.5"><History className="size-4" /> {dish.versions.length} 个版本</span>
            </div>
          </div>
        </div>
      </section>
      {!selected ? (
        <EmptyState icon={FlaskConical} title="还没有版本记录" description="这道菜还在脑子里，先记下想复刻的样子。准备好以后，从第一版开始。" action={<Link to={`/dishes/${dish.id}/versions/new`} className="btn btn-primary"><Plus className="size-4" /> 记下第一版</Link>} />
      ) : (
        <div className="grid items-start gap-6 xl:grid-cols-[minmax(0,1fr)_330px]">
          <div>
            {!isCurrent && dish.status !== "archived" && (
              <div className="mb-4 flex flex-wrap items-center justify-between gap-3 rounded-[var(--radius-md)] border border-[#ead6bb] bg-[#fff8e9] px-4 py-3 text-sm"><span>你正在翻看历史版本 <strong className="font-mono">v{selected.version_no}</strong>，当前版本没有被改动。</span><Button size="sm" variant="secondary" loading={setCurrent.isPending} onClick={() => setCurrent.mutate()}>把这版设为当前</Button></div>
            )}
            <VersionContent version={selected} dish={dish} spaceId={spaceId} nickname={data!.user.nickname} />
          </div>
          <aside className="space-y-5 xl:sticky xl:top-6">
            <section className="card p-4 sm:p-5">
              <div className="mb-3 flex items-center justify-between"><h2 className="display-title text-xl">版本时间线</h2><span className="text-[11px] text-ink-muted">越新越靠上</span></div>
              <div className="relative ml-3 space-y-1 border-l-2 border-line pl-5">
                {dish.versions.map((version) => <TimelineItem key={version.id} version={version} active={version.id === selected.id} current={version.id === dish.current_version?.id} onSelect={() => selectVersion(version.id)} />)}
              </div>
            </section>
            {dish.status !== "archived" && (
              <section className="card p-4 sm:p-5">
                <h2 className="display-title text-lg">这一版，今天做了？</h2>
                <p className="mt-1 text-xs leading-relaxed text-ink-muted">会记下是谁做、什么时候做，以及实际用的 v{selected.version_no}。</p>
                <Textarea value={cookNote} onChange={(event) => setCookNote(event.target.value)} placeholder="这次的小备注（可不填）" maxLength={500} className="mt-3 min-h-16 text-sm" aria-label="烹饪备注" />
                <Button className="mt-3 w-full" icon={ChefHat} loading={cook.isPending} onClick={() => cook.mutate()}>我做好了</Button>
              </section>
            )}
            {dish.cook_logs.length > 0 && (
              <section className="card p-4 sm:p-5">
                <h2 className="display-title text-lg">最近开火</h2>
                <div className="mt-2 divide-y divide-line">
                  {dish.cook_logs.map((log) => <div key={log.id} className="py-2.5"><p className="text-xs font-bold text-ink">{formatDate(log.cooked_at, "M月d日 HH:mm")} · {log.cooked_by.nickname} · v{log.version_no}</p>{log.note && <p className="mt-1 text-xs leading-relaxed text-ink-muted">{log.note}</p>}</div>)}
                </div>
              </section>
            )}
          </aside>
        </div>
      )}
      <ConfirmDialog open={archiveOpen} title="把这道菜收进归档？" description="归档后不出现在普通菜单和今晚推荐里，所有版本与试吃都会保留，之后可以恢复。" confirmLabel="收进归档" danger onClose={() => setArchiveOpen(false)} onConfirm={() => statusChange.mutate("archived")} />
    </div>
  );
}
