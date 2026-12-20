import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { BookmarkPlus, Check, FlaskConical, Save, Utensils } from "lucide-react";
import { useState } from "react";
import { FormProvider, useForm } from "react-hook-form";
import { Link, useNavigate } from "react-router-dom";
import { z } from "zod";
import { useAuth } from "../app/auth";
import { useToast } from "../app/toast";
import { Button, Input, PageIntro, Stars } from "../components/ui";
import {
  emptyVersionValues,
  payloadFromValues,
  VersionFormFields,
  versionFormSchema
} from "../features/version/VersionForm";
import { api, ApiError } from "../lib/api/client";
import type { DishDetail } from "../lib/api/types";

const dishSchema = versionFormSchema.extend({
  name: z.string().refine((value) => value.trim().length > 0, "给这道菜起个名字").refine((value) => value.trim().length <= 60, "菜名最多 60 个字"),
  tags: z.string().max(200, "标签太长了"),
  status: z.enum(["experiment", "signature"])
});
type DishFormValues = z.infer<typeof dishSchema>;

const defaults: DishFormValues = {
  ...emptyVersionValues,
  name: "",
  tags: "",
  status: "experiment",
  outcome: "partial"
};

export function DishCreatePage() {
  const { activeSpace } = useAuth();
  const spaceId = activeSpace!.id;
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { showToast } = useToast();
  const [withVersion, setWithVersion] = useState(true);
  const [score, setScore] = useState(0);
  const [repeat, setRepeat] = useState<boolean | null>(null);
  const [tasteNote, setTasteNote] = useState("");
  const form = useForm<DishFormValues>({
    resolver: zodResolver(dishSchema),
    defaultValues: defaults,
    mode: "onBlur"
  });
  const { register, handleSubmit, watch, formState: { errors } } = form;
  const outcome = watch("outcome");
  const mutation = useMutation({
    mutationFn: (values: DishFormValues) => {
      const tags = [...new Set(values.tags.split(/[,，]/).map((item) => item.trim()).filter(Boolean))].slice(0, 10);
      const first = withVersion ? payloadFromValues(values) : null;
      if (first && score > 0) {
        first.tasting = { score, would_repeat: repeat, note: tasteNote.trim() || null };
      }
      return api<DishDetail>(`/spaces/${spaceId}/dishes`, {
        method: "POST",
        body: JSON.stringify({
          name: values.name.trim(),
          status: withVersion
            ? values.status === "signature" && signatureAllowed
              ? "signature"
              : "experiment"
            : "remake",
          tags,
          cover_media_id: null,
          first_version: first
        })
      });
    },
    onSuccess: async (dish) => {
      for (const queryKey of [["overview", spaceId], ["dishes", spaceId], ["tonight", spaceId]]) {
        await queryClient.invalidateQueries({ queryKey });
      }
      showToast(withVersion ? "已存进我们的菜单。" : "已经放进待复刻，等你们哪天开火。");
      navigate(`/dishes/${dish.id}`, { replace: true });
    },
    onError: (caught) => showToast(caught instanceof ApiError ? caught.message : "这一笔没有保存成功，请稍后再试。", "error")
  });
  const submit = handleSubmit((values) => mutation.mutate(values), () => showToast("还有几处需要调整，已经标在表单里了。", "error"));
  const signatureAllowed = outcome === "success" || outcome === "partial";
  return (
    <div>
      <PageIntro eyebrow="30 秒记一笔" title="把这一次的味道留下来" description="不用写成标准菜谱。照片、菜名、这次改了什么和结果，就已经是一个完整版本。" action={<Link to="/menu" className="btn btn-secondary">先不记了</Link>} />
      <div className="mb-6 grid grid-cols-2 gap-2 rounded-[var(--radius-md)] bg-surface-muted p-1.5">
        <button type="button" onClick={() => setWithVersion(true)} className={`flex min-h-14 items-center justify-center gap-2 rounded-xl px-3 text-sm font-semibold transition ${withVersion ? "bg-surface text-primary shadow-sm" : "text-ink-muted"}`}><Utensils className="size-4" /> 记下做过的一版</button>
        <button type="button" onClick={() => setWithVersion(false)} className={`flex min-h-14 items-center justify-center gap-2 rounded-xl px-3 text-sm font-semibold transition ${!withVersion ? "bg-surface text-primary shadow-sm" : "text-ink-muted"}`}><BookmarkPlus className="size-4" /> 先放待复刻</button>
      </div>
      <FormProvider {...form}>
        <form onSubmit={submit} noValidate className="pb-44 md:pb-24">
          <section className="card mb-6 p-5 sm:p-7">
            <div className="mb-5 flex items-center gap-2"><span className="grid size-7 place-items-center rounded-full bg-primary-soft"><Check className="size-4 text-primary" /></span><h2 className="display-title text-xl">先给它一个名字</h2></div>
            <div>
              <label htmlFor="dish-name" className="field-label">菜名 <span className="text-primary">*</span></label>
              <Input id="dish-name" {...register("name")} className="text-lg font-semibold" placeholder="例如：微波炉巧克力蛋糕" maxLength={60} autoFocus aria-invalid={Boolean(errors.name)} />
              {errors.name && <p className="field-error">{errors.name.message}</p>}
            </div>
            <div className="mt-4">
              <label htmlFor="dish-tags" className="field-label">标签</label>
              <Input id="dish-tags" {...register("tags")} placeholder="微波炉，甜品，低糖（用逗号分开，最多 10 个）" />
              <p className="field-hint">标签帮你们以后更快找到它。</p>
            </div>
            {withVersion && (
              <div className="mt-4">
                <span className="field-label">这道菜现在处于</span>
                <div className="grid gap-2 sm:grid-cols-2">
                  <button type="button" onClick={() => form.setValue("status", "experiment", { shouldDirty: true })} className={`rounded-[var(--radius-md)] border p-3.5 text-left transition ${form.watch("status") === "experiment" ? "border-primary bg-primary-soft" : "border-line"}`}><strong className="block text-sm">还在实验中</strong><span className="text-xs text-ink-muted">还在调整，但已经是当前做法</span></button>
                  <button type="button" disabled={!signatureAllowed} onClick={() => form.setValue("status", "signature", { shouldDirty: true })} className={`rounded-[var(--radius-md)] border p-3.5 text-left transition disabled:cursor-not-allowed disabled:opacity-45 ${form.watch("status") === "signature" ? "border-primary bg-primary-soft" : "border-line"}`}><strong className="block text-sm">已经是招牌</strong><span className="text-xs text-ink-muted">稳定、愿意反复做{signatureAllowed ? "" : "（结果成功或还行时可选）"}</span></button>
                </div>
              </div>
            )}
          </section>
          {withVersion ? (
            <>
              <VersionFormFields spaceId={spaceId} />
              <section className="card mt-6 p-5 sm:p-7">
                <div className="mb-4 flex items-center gap-2"><span className="grid size-7 place-items-center rounded-full bg-primary-soft font-mono text-xs font-bold text-primary">+</span><h2 className="display-title text-xl">先给我的这一口打分</h2><span className="ml-auto text-xs text-ink-muted">可以跳过</span></div>
                <div className="flex flex-wrap items-center gap-3"><span className="text-sm text-ink-muted">这一版几分？</span><Stars value={score} onChange={setScore} size={18} />{score > 0 && <span className="text-sm font-bold text-[#8a4f0f]">{["", "翻车", "将就", "还能吃", "不错", "招牌"][score]}</span>}</div>
                {score > 0 && (
                  <>
                    <div className="mt-3 flex flex-wrap items-center gap-2"><span className="text-sm text-ink-muted">还愿意再做吗？</span><button type="button" onClick={() => setRepeat(true)} className={`chip min-h-9 px-3 text-xs ${repeat === true ? "chip-active" : ""}`}>愿意</button><button type="button" onClick={() => setRepeat(false)} className={`chip min-h-9 px-3 text-xs ${repeat === false ? "chip-active" : ""}`}>先不要了</button></div>
                    <Input value={tasteNote} onChange={(event) => setTasteNote(event.target.value)} placeholder="试吃备注：哪里刚好，哪里还差一点？（可不填）" className="mt-3" maxLength={500} />
                  </>
                )}
              </section>
            </>
          ) : (
            <div className="rounded-[var(--radius-lg)] border border-dashed border-line bg-surface-muted/60 p-6 text-center"><BookmarkPlus className="mx-auto mb-3 size-7 text-herb" /><p className="text-sm font-bold">先记下想复刻的样子</p><p className="mt-1 text-xs leading-relaxed text-ink-muted">待复刻的菜可以没有版本。等真正做过一次，再从详情页记下 v1。</p></div>
          )}
          <div className="fixed inset-x-0 bottom-[max(70px,calc(62px+env(safe-area-inset-bottom)))] z-30 border-t border-line bg-bg/95 px-4 py-3 shadow-[0_-8px_24px_rgba(64,44,24,0.06)] backdrop-blur md:bottom-0 lg:left-[232px]">
            <div className="mx-auto flex max-w-[1120px] items-center justify-between gap-4">
              <p className="hidden text-xs text-ink-muted sm:block">只填菜名和「这次改了什么」也能保存。</p>
              <Button type="submit" icon={withVersion ? Save : FlaskConical} loading={mutation.isPending} className="w-full sm:w-auto">{withVersion ? "存进我们的菜单" : "放进待复刻"}</Button>
            </div>
          </div>
        </form>
      </FormProvider>
    </div>
  );
}
