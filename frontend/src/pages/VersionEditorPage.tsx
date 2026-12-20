import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowLeft, Save } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { FormProvider, useForm } from "react-hook-form";
import { Link, useBlocker, useNavigate, useParams, useSearchParams } from "react-router-dom";
import { useAuth } from "../app/auth";
import { useToast } from "../app/toast";
import {
  ConfirmDialog,
  ErrorState,
  LoadingBlock,
  PageIntro
} from "../components/ui";
import {
  emptyVersionValues,
  payloadFromValues,
  valuesFromVersion,
  VersionFormFields,
  versionFormSchema,
  type VersionFormValues
} from "../features/version/VersionForm";
import { api, ApiError } from "../lib/api/client";
import type { DishDetail, VersionDetail } from "../lib/api/types";

function draftKey(dishId: string, baseId: string, userId: string) {
  return `banshao:draft:version:${dishId}:${baseId}:${userId}`;
}

function readDraft(key: string, fallback: VersionFormValues): VersionFormValues {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    const saved = JSON.parse(raw) as { updatedAt?: number; version?: number; values?: unknown };
    if (!saved.updatedAt || Date.now() - saved.updatedAt > 7 * 86400 * 1000 || saved.version !== 1) return fallback;
    const parsed = versionFormSchema.safeParse(saved.values);
    return parsed.success ? parsed.data : fallback;
  } catch {
    return fallback;
  }
}

function EditorForm({
  dish,
  version,
  base,
  userId,
  spaceId
}: {
  dish: DishDetail;
  version: VersionDetail | null;
  base: VersionDetail | null;
  userId: string;
  spaceId: string;
}) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { showToast } = useToast();
  const key = draftKey(dish.id, version?.id ?? base?.id ?? "new", userId);
  const initial = version
    ? valuesFromVersion(version)
    : base
      ? { ...valuesFromVersion(base), version_title: "" }
      : emptyVersionValues;
  const defaultValues = useRef(readDraft(key, initial)).current;
  const [setAsCurrent, setSetAsCurrent] = useState(defaultValues.outcome !== "failed");
  const savedRef = useRef(false);
  const form = useForm<VersionFormValues>({
    resolver: zodResolver(versionFormSchema),
    defaultValues,
    mode: "onBlur"
  });
  const { watch, handleSubmit, reset, formState: { errors, isDirty, isSubmitting } } = form;
  useEffect(() => {
    const subscription = watch((values) => {
      if (savedRef.current) return;
      try {
        localStorage.setItem(key, JSON.stringify({ values, updatedAt: Date.now(), version: 1 }));
      } catch {
        // Draft persistence is best-effort when browser storage is unavailable.
      }
    });
    return () => subscription.unsubscribe();
  }, [key, watch]);
  const blocker = useBlocker(
    ({ currentLocation, nextLocation }) =>
      !savedRef.current && isDirty && currentLocation.pathname !== nextLocation.pathname
  );
  const mutation = useMutation({
    mutationFn: (values: VersionFormValues) => {
      const payload = payloadFromValues(values);
      if (version) {
        return api<VersionDetail>(`/versions/${version.id}`, {
          method: "PATCH",
          body: JSON.stringify({ ...payload, revision: version.revision })
        });
      }
      return api<VersionDetail>(`/dishes/${dish.id}/versions`, {
        method: "POST",
        body: JSON.stringify({
          ...payload,
          based_on_version_id: base?.id ?? null,
          set_as_current: setAsCurrent
        })
      });
    },
    onSuccess: async (result, values) => {
      savedRef.current = true;
      localStorage.removeItem(key);
      reset(values);
      for (const queryKey of [["dish", spaceId, dish.id], ["overview", spaceId], ["dishes", spaceId], ["tonight", spaceId]]) {
        await queryClient.invalidateQueries({ queryKey });
      }
      showToast(values.outcome === "failed" && !version ? "翻车版本也收进配方里了。" : "已存进我们的菜单。");
      navigate(`/dishes/${dish.id}?version_id=${result.id}`, { replace: true });
    },
    onError: (caught) => {
      if (caught instanceof ApiError && caught.code === "REVISION_CONFLICT") {
        showToast("TA 刚刚更新了这份内容，请刷新后再改，不会覆盖对方的版本。", "error");
      } else {
        showToast(caught instanceof ApiError ? caught.message : "这一版没有保存成功，请再试一次。", "error");
      }
    }
  });
  const submit = handleSubmit(
    (values) => mutation.mutate(values),
    () => showToast("还有几处没填完整，已经在对应位置标出来了。", "error")
  );
  const watchedOutcome = watch("outcome");
  return (
    <div>
      <div className="mb-4"><Link to={`/dishes/${dish.id}${version ? `?version_id=${version.id}` : ""}`} className="inline-flex min-h-11 items-center gap-1.5 text-sm font-semibold text-ink-muted hover:text-primary"><ArrowLeft className="size-4" /> 回到{dish.name}</Link></div>
      <PageIntro
        eyebrow={version ? `编辑 v${version.version_no}` : base ? `基于 v${base.version_no} 改良` : "从第一版开始"}
        title={`${dish.name} · ${version ? `v${version.version_no}` : base ? `v${base.version_no + 1}` : "v1"}`}
        description={base && !version ? "配方已经替你抄好了。只改这次真正调整的部分，旧版本会完整保留。" : "不用一次写全。先把这次改了什么和结果记下来，就已经很有用。"}
      />
      {errors.root?.message && <div role="alert" className="mb-4 rounded-xl border border-danger/20 bg-[#fff3f0] px-4 py-3 text-sm text-danger">{errors.root.message}</div>}
      <FormProvider {...form}>
        <form onSubmit={submit} noValidate className="pb-44 md:pb-24">
          <VersionFormFields spaceId={spaceId} />
          {!version && (
            <section className="card mt-6 p-5 sm:p-6">
              <label className="flex cursor-pointer items-start gap-3">
                <input type="checkbox" checked={setAsCurrent} onChange={(event) => setSetAsCurrent(event.target.checked)} className="mt-1 size-4 accent-[var(--color-primary)]" />
                <span><strong className="block text-sm">保存后把这版设为当前版本</strong><span className="mt-0.5 block text-xs leading-relaxed text-ink-muted">原来的当前版本不会消失，仍然可以从时间线里翻到。</span></span>
              </label>
              {watchedOutcome === "failed" && setAsCurrent && <p className="mt-3 rounded-xl bg-[#f2e8ec] px-3.5 py-2.5 text-xs leading-relaxed text-[#7a4e5b]">这版是翻车结果。设为当前后，它不会进入今晚推荐；如果原来已是招牌，会自动回到「实验中」。</p>}
            </section>
          )}
          <div className="fixed inset-x-0 bottom-[max(70px,calc(62px+env(safe-area-inset-bottom)))] z-30 border-t border-line bg-bg/95 px-4 py-3 shadow-[0_-8px_24px_rgba(64,44,24,0.06)] backdrop-blur md:bottom-0 md:pl-5 lg:left-[232px]">
            <div className="mx-auto flex max-w-[1120px] items-center justify-between gap-4">
              <div className="hidden text-xs text-ink-muted sm:block">{isDirty ? "草稿会自动留在这台设备上，保存成功后清除。" : "还没有改动。"}</div>
              <button type="submit" disabled={isSubmitting || mutation.isPending || (!version && !isDirty && base === null)} className="btn btn-primary w-full sm:w-auto"><Save className="size-4" />{mutation.isPending ? "正在保存…" : version ? "保存这次修改" : setAsCurrent ? "存下这一版并设为当前" : "存下这一版（不设为当前）"}</button>
            </div>
          </div>
        </form>
      </FormProvider>
      <ConfirmDialog open={blocker.state === "blocked"} title="这一版还没保存" description="离开不会丢掉自动草稿，但这次修改还没有进入菜单。确定先离开吗？" confirmLabel="带着草稿离开" danger onClose={() => blocker.reset?.()} onConfirm={() => blocker.proceed?.()} />
    </div>
  );
}

export function VersionEditorPage() {
  const { dishId = "", versionId } = useParams();
  const [searchParams] = useSearchParams();
  const { activeSpace, data } = useAuth();
  const spaceId = activeSpace!.id;
  const editing = Boolean(versionId);
  const requestedVersion = versionId ?? searchParams.get("from") ?? undefined;
  const query = useQuery({
    queryKey: ["dish", spaceId, dishId, requestedVersion ?? "editor-base"],
    queryFn: () => api<DishDetail>(`/dishes/${dishId}${requestedVersion ? `?version_id=${requestedVersion}` : ""}`),
    staleTime: 0
  });
  if (query.isPending) return <div className="space-y-5"><LoadingBlock lines={2} /><LoadingBlock lines={8} /></div>;
  if (query.isError) return <ErrorState title="无法打开版本编辑器" message={query.error instanceof ApiError ? query.error.message : "请刷新后再试。"} onRetry={() => query.refetch()} />;
  const dish = query.data;
  const requested = dish.versions.find((item) => item.id === requestedVersion) ?? null;
  if (editing && !requested) return <ErrorState title="找不到这个版本" message="它可能不属于这道菜，请回到菜品详情重新选择。" />;
  if (dish.status === "archived") return <ErrorState title="这道菜已归档" message="请先回到菜品详情恢复它，再继续研发或编辑版本。" />;
  const selected = dish.versions.find((item) => item.id === (versionId ?? requestedVersion ?? dish.current_version?.id));
  const base = !versionId ? selected ?? null : null;
  const contextVersion = base && dish.selected_version?.id === base.id ? dish.selected_version : null;
  return (
    <EditorForm
      key={`${dishId}-${versionId ?? base?.id ?? "new"}`}
      dish={dish}
      version={versionId ? dish.selected_version : null}
      base={contextVersion}
      userId={data!.user.id}
      spaceId={spaceId}
    />
  );
}
