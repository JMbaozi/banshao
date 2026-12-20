import { ArrowDown, ArrowUp, ImagePlus, Plus, Trash2 } from "lucide-react";
import { useRef, useState, type ChangeEvent } from "react";
import { useFieldArray, useFormContext } from "react-hook-form";
import { z } from "zod";
import { useToast } from "../../app/toast";
import { Button, Select, Textarea } from "../../components/ui";
import { api, ApiError } from "../../lib/api/client";
import type { Equipment, EquipmentParam, Ingredient, MediaAsset, Step, VersionPayload, VersionOutcome } from "../../lib/api/types";

const optionalNumber = (min: number, max: number, message: string) =>
  z.string().refine((value) => {
    if (!value.trim()) return true;
    const parsed = Number(value);
    return Number.isInteger(parsed) && parsed >= min && parsed <= max;
  }, message);

export const versionFormSchema = z.object({
  version_title: z.string().max(60, "版本名最多 60 个字"),
  source_type: z.enum(["original", "adapted"]),
  source_name: z.string().max(80, "来源名最多 80 个字"),
  source_url: z.string().max(500, "链接最多 500 个字符").refine(
    (value) => !value.trim() || /^https?:\/\/\S+$/i.test(value.trim()),
    "来源链接需要以 http:// 或 https:// 开头"
  ),
  change_summary: z.string().refine((value) => value.trim().length > 0, "写一句这次改了什么").refine((value) => value.trim().length <= 300, "最多 300 个字"),
  outcome: z.enum(["untested", "success", "partial", "failed"]),
  result_note: z.string().max(1000, "结果说明最多 1000 个字"),
  next_change: z.string().max(500, "下次调整最多 500 个字"),
  ingredients: z.array(z.object({
    name: z.string().refine((value) => value.trim().length > 0, "食材名不能为空").refine((value) => value.trim().length <= 60, "最多 60 个字"),
    amount: z.string().max(30, "用量最多 30 个字"),
    unit: z.string().max(20, "单位最多 20 个字"),
    note: z.string().max(120, "备注最多 120 个字")
  })).max(40, "最多 40 项食材"),
  steps: z.array(z.object({
    text: z.string().refine((value) => value.trim().length > 0, "步骤内容不能为空").refine((value) => value.trim().length <= 1000, "最多 1000 个字"),
    duration_min: z.string().refine((value) => {
      if (!value) return true;
      const parsed = Number(value);
      return Number.isInteger(parsed) && parsed >= 0 && parsed <= 1440;
    }, "请输入 0—1440 的整数分钟"),
    tip: z.string().max(300, "小提示最多 300 个字")
  })).max(50, "最多 50 步"),
  equipment: z.array(z.enum(["stove", "microwave", "oven", "air_fryer", "no_cook", "other"])),
  equipment_params: z.array(z.object({
    equipment: z.enum(["stove", "microwave", "oven", "air_fryer", "no_cook", "other"]),
    setting: z.string().refine((value) => value.trim().length > 0, "写一下设备参数").refine((value) => value.trim().length <= 300, "最多 300 个字")
  })).refine((items) => new Set(items.map((item) => item.equipment)).size === items.length, "每个设备只保留一条参数"),
  time_minutes: optionalNumber(1, 1440, "耗时请输入 1—1440 的整数分钟"),
  servings: optionalNumber(1, 20, "份数请输入 1—20 的整数"),
  media_ids: z.array(z.string()).max(6, "最多放 6 张照片")
});

export type VersionFormValues = z.infer<typeof versionFormSchema>;

export const emptyVersionValues: VersionFormValues = {
  version_title: "",
  source_type: "original",
  source_name: "",
  source_url: "",
  change_summary: "",
  outcome: "untested",
  result_note: "",
  next_change: "",
  ingredients: [],
  steps: [],
  equipment: [],
  equipment_params: [],
  time_minutes: "",
  servings: "",
  media_ids: []
};

export function valuesFromVersion(version: {
  version_title: string | null;
  source_type: "original" | "adapted";
  source_name: string | null;
  source_url: string | null;
  change_summary: string;
  outcome: VersionOutcome;
  result_note: string | null;
  next_change: string | null;
  ingredients: Ingredient[];
  steps: Step[];
  equipment: Equipment[];
  equipment_params: EquipmentParam[];
  time_minutes: number | null;
  servings: number | null;
  media: MediaAsset[];
}): VersionFormValues {
  return {
    version_title: version.version_title ?? "",
    source_type: version.source_type,
    source_name: version.source_name ?? "",
    source_url: version.source_url ?? "",
    change_summary: version.change_summary,
    outcome: version.outcome,
    result_note: version.result_note ?? "",
    next_change: version.next_change ?? "",
    ingredients: version.ingredients.map((item) => ({
      name: item.name,
      amount: item.amount ?? "",
      unit: item.unit ?? "",
      note: item.note ?? ""
    })),
    steps: version.steps.map((item) => ({
      text: item.text,
      duration_min: item.duration_min === null || item.duration_min === undefined ? "" : String(item.duration_min),
      tip: item.tip ?? ""
    })),
    equipment: version.equipment,
    equipment_params: version.equipment_params.map((item) => ({ ...item })),
    time_minutes: version.time_minutes === null ? "" : String(version.time_minutes),
    servings: version.servings === null ? "" : String(version.servings),
    media_ids: version.media.map((item) => item.id)
  };
}

function nullIfBlank(value: string) {
  return value.trim() || null;
}

export function payloadFromValues(values: VersionFormValues): VersionPayload {
  return {
    version_title: nullIfBlank(values.version_title),
    source_type: values.source_type,
    source_name: nullIfBlank(values.source_name),
    source_url: nullIfBlank(values.source_url),
    change_summary: values.change_summary.trim(),
    outcome: values.outcome,
    result_note: nullIfBlank(values.result_note),
    next_change: nullIfBlank(values.next_change),
    ingredients: values.ingredients.map((item) => ({
      name: item.name.trim(),
      amount: nullIfBlank(item.amount),
      unit: nullIfBlank(item.unit),
      note: nullIfBlank(item.note)
    })),
    steps: values.steps.map((item) => ({
      text: item.text.trim(),
      duration_min: item.duration_min === "" ? null : Number(item.duration_min),
      tip: nullIfBlank(item.tip)
    })),
    equipment: values.equipment,
    equipment_params: values.equipment_params.map((item) => ({
      equipment: item.equipment,
      setting: item.setting.trim()
    })),
    time_minutes: values.time_minutes === "" ? null : Number(values.time_minutes),
    servings: values.servings === "" ? null : Number(values.servings),
    media_ids: values.media_ids
  };
}

function PhotoUploader({ spaceId }: { spaceId: string }) {
  const { watch, setValue } = useFormContext<VersionFormValues>();
  const { showToast } = useToast();
  const mediaIds = watch("media_ids");
  const [uploading, setUploading] = useState(false);
  const inputRef = useRef<HTMLInputElement>(null);
  const onFiles = async (event: ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(event.target.files ?? []);
    event.target.value = "";
    if (!files.length) return;
    if (mediaIds.length + files.length > 6) {
      showToast("一个版本最多放 6 张照片。", "error");
      return;
    }
    const accepted = files.filter((file) => {
      if (!["image/jpeg", "image/png", "image/webp"].includes(file.type)) {
        showToast(`${file.name} 不是支持的 JPG、PNG 或 WebP。`, "error");
        return false;
      }
      if (file.size > 10 * 1024 * 1024) {
        showToast(`${file.name} 超过 10MB，先压缩一下。`, "error");
        return false;
      }
      return true;
    });
    if (!accepted.length) return;
    setUploading(true);
    const uploaded: MediaAsset[] = [];
    for (const file of accepted) {
      try {
        const body = new FormData();
        body.append("file", file);
        const asset = await api<MediaAsset>(`/spaces/${spaceId}/media`, { method: "POST", body });
        uploaded.push(asset);
      } catch (caught) {
        showToast(caught instanceof ApiError ? caught.message : `${file.name} 上传失败，可以重试。`, "error");
      }
    }
    if (uploaded.length) {
      setValue("media_ids", [...mediaIds, ...uploaded.map((item) => item.id)], { shouldDirty: true });
    }
    setUploading(false);
  };
  const remove = (mediaId: string) => {
    setValue("media_ids", mediaIds.filter((id) => id !== mediaId), { shouldDirty: true });
  };
  return (
    <div>
      <div className="grid grid-cols-3 gap-2.5 sm:grid-cols-6">
        {mediaIds.map((mediaId) => (
          <div key={mediaId} className="group relative aspect-square overflow-hidden rounded-xl border border-line bg-surface-muted">
            <img src={`/api/v1/media/${mediaId}?variant=thumb`} alt="版本照片" className="size-full object-cover" />
            <button type="button" onClick={() => remove(mediaId)} aria-label="移除照片" className="absolute right-1 top-1 grid size-8 place-items-center rounded-full bg-ink/75 text-white opacity-90 transition hover:bg-danger group-hover:opacity-100"><Trash2 className="size-3.5" /></button>
          </div>
        ))}
        {mediaIds.length < 6 && (
          <button type="button" onClick={() => inputRef.current?.click()} disabled={uploading} className="grid aspect-square place-items-center rounded-xl border border-dashed border-control-border bg-surface text-center text-ink-muted transition hover:border-primary hover:text-primary disabled:opacity-50">
            <span><ImagePlus className="mx-auto mb-1 size-5" /><span className="text-[11px] font-semibold">{uploading ? "上传中…" : "加照片"}</span></span>
          </button>
        )}
      </div>
      <input ref={inputRef} type="file" accept="image/jpeg,image/png,image/webp" multiple className="sr-only" onChange={onFiles} />
      <p className="field-hint">最多 6 张，单张不超过 10MB。会上传并压缩成 WebP。</p>
    </div>
  );
}

export function VersionFormFields({ spaceId }: { spaceId: string }) {
  const form = useFormContext<VersionFormValues>();
  const { register, watch, setValue, control, formState: { errors } } = form;
  const ingredients = useFieldArray({ control, name: "ingredients" });
  const steps = useFieldArray({ control, name: "steps" });
  const params = useFieldArray({ control, name: "equipment_params" });
  const equipment = watch("equipment");
  const outcome = watch("outcome");
  const paramsValue = watch("equipment_params");
  const equipmentOptions: { value: Equipment; label: string }[] = [
    { value: "stove", label: "灶台" }, { value: "microwave", label: "微波炉" }, { value: "oven", label: "烤箱" },
    { value: "air_fryer", label: "空气炸锅" }, { value: "no_cook", label: "免开火" }, { value: "other", label: "其他" }
  ];
  return (
    <div className="space-y-6">
      <section className="card p-5 sm:p-7">
        <div className="mb-5 flex items-center gap-2"><span className="grid size-7 place-items-center rounded-full bg-primary-soft font-mono text-xs font-bold text-primary">01</span><h2 className="display-title text-xl">先记下最重要的</h2></div>
        <div className="space-y-5">
          <div>
            <label htmlFor="change_summary" className="field-label">这次改了什么 <span className="text-primary">*</span></label>
            <Textarea id="change_summary" {...register("change_summary")} className="min-h-28 text-base" placeholder="例如：糖从 40g 减到 30g，微波炉改成 700W 3 分钟。" aria-invalid={Boolean(errors.change_summary)} />
            {errors.change_summary && <p className="field-error">{errors.change_summary.message}</p>}
          </div>
          <div>
            <span className="field-label">这次的结果</span>
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
              {([
                ["untested", "还没试", "先留个想法"], ["success", "成功", "愿意再做"], ["partial", "还行", "有亮点也有遗憾"], ["failed", "翻车", "把原因留下来"]
              ] as const).map(([value, label, note]) => (
                <button key={value} type="button" onClick={() => setValue("outcome", value, { shouldDirty: true })} className={`min-h-16 rounded-[var(--radius-md)] border px-3 py-2 text-left transition ${outcome === value ? "border-primary bg-primary-soft text-primary-hover" : "border-line bg-surface hover:border-control-border"}`} aria-pressed={outcome === value}>
                  <strong className="block text-sm">{label}</strong><span className="mt-0.5 block text-[11px] opacity-70">{note}</span>
                </button>
              ))}
            </div>
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div><label htmlFor="result_note" className="field-label">结果说明</label><Textarea id="result_note" {...register("result_note")} className="min-h-24" placeholder="哪里刚好，哪里还差一点？" />{errors.result_note && <p className="field-error">{errors.result_note.message}</p>}</div>
            <div><label htmlFor="next_change" className="field-label">下次想怎么改</label><Textarea id="next_change" {...register("next_change")} className="min-h-24" placeholder="下次可以少 30 秒，或者多放一点可可粉。" />{errors.next_change && <p className="field-error">{errors.next_change.message}</p>}</div>
          </div>
        </div>
      </section>

      <section className="card p-5 sm:p-7">
        <div className="mb-5 flex items-center gap-2"><span className="grid size-7 place-items-center rounded-full bg-primary-soft font-mono text-xs font-bold text-primary">02</span><h2 className="display-title text-xl">照片、时间和设备</h2><span className="ml-auto text-xs text-ink-muted">都可以先跳过</span></div>
        <PhotoUploader spaceId={spaceId} />
        <div className="mt-5 grid gap-4 sm:grid-cols-3">
          <div><label htmlFor="time_minutes" className="field-label">大概多久</label><div className="relative"><input id="time_minutes" {...register("time_minutes")} inputMode="numeric" className="input-base pr-12" placeholder="15" /><span className="absolute right-3.5 top-1/2 -translate-y-1/2 text-xs text-ink-muted">分钟</span></div>{errors.time_minutes && <p className="field-error">{errors.time_minutes.message}</p>}</div>
          <div><label htmlFor="servings" className="field-label">做几人份</label><div className="relative"><input id="servings" {...register("servings")} inputMode="numeric" className="input-base pr-10" placeholder="2" /><span className="absolute right-3.5 top-1/2 -translate-y-1/2 text-xs text-ink-muted">人</span></div>{errors.servings && <p className="field-error">{errors.servings.message}</p>}</div>
          <div><label htmlFor="version_title" className="field-label">给这版起个名字</label><input id="version_title" {...register("version_title")} className="input-base" placeholder="例如：减糖版" /></div>
        </div>
        <div className="mt-5">
          <span className="field-label">用了哪些设备</span>
          <div className="flex flex-wrap gap-2">{equipmentOptions.map((item) => { const active = equipment.includes(item.value); return <button key={item.value} type="button" onClick={() => setValue("equipment", active ? equipment.filter((value) => value !== item.value) : [...equipment, item.value], { shouldDirty: true })} className={`chip ${active ? "chip-active" : ""}`} aria-pressed={active}>{item.label}</button>; })}</div>
        </div>
        <div className="mt-4">
          {params.fields.map((field, index) => (
            <div key={field.id} className="mb-2 grid gap-2 sm:grid-cols-[150px_1fr_auto]">
              <Select {...register(`equipment_params.${index}.equipment`)} aria-label="设备">{equipmentOptions.map((item) => <option key={item.value} value={item.value}>{item.label}</option>)}</Select>
              <input {...register(`equipment_params.${index}.setting`)} className="input-base" placeholder="例如：700W，3 分钟，中途搅拌" aria-label="设备参数" />
              <button type="button" onClick={() => params.remove(index)} aria-label="删除设备参数" className="btn btn-ghost btn-icon"><Trash2 className="size-4" /></button>
            </div>
          ))}
          {errors.equipment_params?.root?.message && <p className="field-error">{errors.equipment_params.root.message}</p>}
          {equipment.length > 0 && params.fields.length < equipment.length && <button type="button" onClick={() => { const missing = equipment.find((item) => !paramsValue.some((param) => param.equipment === item)); params.append({ equipment: missing ?? equipment[0] ?? "stove", setting: "" }); }} className="mt-1 inline-flex min-h-10 items-center gap-1 text-xs font-semibold text-primary"><Plus className="size-3.5" /> 补一条具体参数</button>}
        </div>
      </section>

      <section className="card p-5 sm:p-7">
        <div className="mb-5 flex items-center gap-2"><span className="grid size-7 place-items-center rounded-full bg-primary-soft font-mono text-xs font-bold text-primary">03</span><h2 className="display-title text-xl">食材与步骤</h2><span className="ml-auto text-xs text-ink-muted">之后也能补</span></div>
        <div>
          <div className="mb-3 flex items-center justify-between"><h3 className="text-sm font-bold">食材</h3><Button type="button" variant="secondary" size="sm" icon={Plus} onClick={() => ingredients.append({ name: "", amount: "", unit: "", note: "" })}>加一项</Button></div>
          {ingredients.fields.length === 0 && <p className="rounded-xl bg-surface-muted px-4 py-4 text-center text-xs text-ink-muted">先不用急着写全，关键的那半勺最值得记。</p>}
          <div className="space-y-2.5">
            {ingredients.fields.map((field, index) => (
              <div key={field.id} className="rounded-[var(--radius-md)] border border-line bg-bg/40 p-3">
                <div className="grid gap-2 sm:grid-cols-[1.3fr_.7fr_.6fr_1fr_auto]">
                  <input {...register(`ingredients.${index}.name`)} className="input-base" placeholder="食材名" aria-label={`食材 ${index + 1} 名称`} />
                  <input {...register(`ingredients.${index}.amount`)} className="input-base" placeholder="用量" aria-label={`食材 ${index + 1} 用量`} />
                  <input {...register(`ingredients.${index}.unit`)} className="input-base" placeholder="单位" aria-label={`食材 ${index + 1} 单位`} />
                  <input {...register(`ingredients.${index}.note`)} className="input-base" placeholder="备注（可选）" aria-label={`食材 ${index + 1} 备注`} />
                  <div className="flex justify-end">
                    <button type="button" onClick={() => ingredients.remove(index)} className="btn btn-ghost btn-icon" aria-label="删除食材"><Trash2 className="size-4" /></button>
                  </div>
                </div>
                {errors.ingredients?.[index]?.name && <p className="field-error">{errors.ingredients[index]?.name?.message}</p>}
              </div>
            ))}
          </div>
          {errors.ingredients?.message && <p className="field-error">{errors.ingredients.message}</p>}
        </div>
        <div className="my-6 h-px bg-line" />
        <div>
          <div className="mb-3 flex items-center justify-between"><h3 className="text-sm font-bold">步骤</h3><Button type="button" variant="secondary" size="sm" icon={Plus} onClick={() => steps.append({ text: "", duration_min: "", tip: "" })}>加一步</Button></div>
          {steps.fields.length === 0 && <p className="rounded-xl bg-surface-muted px-4 py-4 text-center text-xs text-ink-muted">简短的步骤也很有用。下次照着做，少凭感觉。</p>}
          <div className="space-y-3">
            {steps.fields.map((field, index) => (
              <div key={field.id} className="rounded-[var(--radius-md)] border border-line bg-bg/40 p-3">
                <div className="flex items-center justify-between"><span className="font-mono text-xs font-bold text-ink-muted">STEP {index + 1}</span><div className="flex">
                  <button type="button" disabled={index === 0} onClick={() => steps.swap(index, index - 1)} className="btn btn-ghost btn-icon disabled:opacity-30" aria-label="上移步骤"><ArrowUp className="size-4" /></button>
                  <button type="button" disabled={index === steps.fields.length - 1} onClick={() => steps.swap(index, index + 1)} className="btn btn-ghost btn-icon disabled:opacity-30" aria-label="下移步骤"><ArrowDown className="size-4" /></button>
                  <button type="button" onClick={() => steps.remove(index)} className="btn btn-ghost btn-icon text-danger" aria-label="删除步骤"><Trash2 className="size-4" /></button>
                </div></div>
                <Textarea {...register(`steps.${index}.text`)} className="mt-2 min-h-20 bg-surface" placeholder="这一步做什么？" aria-label={`步骤 ${index + 1} 内容`} />
                {errors.steps?.[index]?.text && <p className="field-error">{errors.steps[index]?.text?.message}</p>}
                <div className="mt-2 grid gap-2 sm:grid-cols-[150px_1fr]">
                  <div className="relative"><input {...register(`steps.${index}.duration_min`)} className="input-base bg-surface pr-10" inputMode="numeric" placeholder="0" aria-label={`步骤 ${index + 1} 用时`} /><span className="absolute right-3 top-1/2 -translate-y-1/2 text-xs text-ink-muted">分钟</span></div>
                  <input {...register(`steps.${index}.tip`)} className="input-base bg-surface" placeholder="小提示（可选）" aria-label={`步骤 ${index + 1} 小提示`} />
                </div>
                {errors.steps?.[index]?.duration_min && <p className="field-error">{errors.steps[index]?.duration_min?.message}</p>}
              </div>
            ))}
          </div>
          {errors.steps?.message && <p className="field-error">{errors.steps.message}</p>}
        </div>
      </section>

      <section className="card p-5 sm:p-7">
        <div className="mb-5 flex items-center gap-2"><span className="grid size-7 place-items-center rounded-full bg-primary-soft font-mono text-xs font-bold text-primary">04</span><h2 className="display-title text-xl">它从哪里来</h2><span className="ml-auto text-xs text-ink-muted">自创也可以只填一句</span></div>
        <div className="grid gap-4 sm:grid-cols-2">
          <div><label htmlFor="source_type" className="field-label">这版是</label><Select id="source_type" {...register("source_type")}><option value="original">自己琢磨的自创</option><option value="adapted">照着教程或别人的菜改的</option></Select></div>
          <div><label htmlFor="source_name" className="field-label">来源叫什么</label><input id="source_name" {...register("source_name")} className="input-base" placeholder="博主名、教程名（可选）" /></div>
          <div className="sm:col-span-2"><label htmlFor="source_url" className="field-label">原链接</label><input id="source_url" {...register("source_url")} className="input-base" placeholder="https://…（可选）" />{errors.source_url && <p className="field-error">{errors.source_url.message}</p>}</div>
        </div>
      </section>
    </div>
  );
}
