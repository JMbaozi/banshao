import { useQueryClient } from "@tanstack/react-query";
import { ChevronLeft, DoorOpen, KeyRound, Plus, UsersRound } from "lucide-react";
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useAuth } from "../app/auth";
import { useToast } from "../app/toast";
import { Button, Input } from "../components/ui";
import { api, ApiError } from "../lib/api/client";
import type { SpaceDetail } from "../lib/api/types";

function extractToken(input: string) {
  const trimmed = input.trim();
  if (trimmed.includes("/invite/")) return trimmed.split("/invite/")[1]?.split(/[?#]/)[0] ?? "";
  return trimmed;
}

export function OnboardingPage() {
  const { data, refresh, setActiveSpace } = useAuth();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { showToast } = useToast();
  const [mode, setMode] = useState<"create" | "join">("create");
  const [forceForm, setForceForm] = useState(false);
  const [name, setName] = useState("我们的厨房");
  const [invite, setInvite] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  if (!data) return null;
  if (data.spaces.length > 0 && mode === "create" && !forceForm) {
    return (
      <div>
        <div className="mb-4 grid size-12 place-items-center rounded-full bg-herb/10 text-herb"><DoorOpen className="size-6" /></div>
        <p className="eyebrow mb-3">厨房已经开火</p>
        <h1 className="display-title text-4xl">你已经有一间厨房了</h1>
        <p className="mt-3 text-sm text-ink-muted">可以直接回到菜单，也可以再创建或加入另一个空间。</p>
        <Button className="mt-7 w-full" onClick={() => navigate("/")}>回到首页</Button>
        <button type="button" className="mt-3 min-h-11 w-full text-sm font-semibold text-primary" onClick={() => setForceForm(true)}>再新建一间厨房</button>
        <button type="button" className="min-h-11 w-full text-sm font-semibold text-ink-muted" onClick={() => setMode("join")}>输入邀请，加入另一个空间</button>
      </div>
    );
  }
  const submit = async () => {
    setError("");
    if (mode === "create" && !name.trim()) {
      setError("给厨房起个名字吧。");
      return;
    }
    const token = extractToken(invite);
    if (mode === "join" && token.length < 20) {
      setError("邀请码或邀请链接看起来不完整。");
      return;
    }
    setBusy(true);
    try {
      const space = mode === "create"
        ? await api<SpaceDetail>("/spaces", { method: "POST", body: JSON.stringify({ name: name.trim() }) })
        : await api<SpaceDetail>("/invites/accept", { method: "POST", body: JSON.stringify({ token }) });
      await queryClient.invalidateQueries({ queryKey: ["me"] });
      await refresh();
      setActiveSpace(space.id);
      showToast(mode === "create" ? "厨房开好了，先记一道菜吧。" : "已经加入这间厨房。");
      navigate("/", { replace: true });
    } catch (caught) {
      setError(caught instanceof ApiError ? caught.message : "操作没有成功，请稍后再试。");
    } finally {
      setBusy(false);
    }
  };
  return (
    <div className="mx-auto max-w-lg px-5 py-10 sm:px-8">
      {data.spaces.length > 0 && (
        <button type="button" onClick={() => { if (forceForm) setForceForm(false); else setMode("create"); }} className="mb-6 inline-flex min-h-11 items-center gap-1 text-sm text-ink-muted">
          <ChevronLeft className="size-4" /> 返回
        </button>
      )}
      <div className="mb-5 grid size-14 place-items-center rounded-full bg-primary-soft text-primary"><UsersRound className="size-7" /></div>
      <p className="eyebrow mb-3">最后一小步</p>
      <h1 className="display-title text-4xl">把菜单放进两个人的空间</h1>
      <p className="mt-3 text-sm leading-relaxed text-ink-muted">一个人也能先用；另一位的席位可以空着，等 TA 拿着邀请来。</p>
      <div className="mt-7 grid grid-cols-2 gap-2 rounded-[var(--radius-md)] bg-surface-muted p-1.5">
        <button type="button" onClick={() => setMode("create")} className={`flex min-h-11 items-center justify-center gap-2 rounded-xl text-sm font-semibold transition ${mode === "create" ? "bg-surface text-primary shadow-sm" : "text-ink-muted"}`}><Plus className="size-4" /> 新建厨房</button>
        <button type="button" onClick={() => setMode("join")} className={`flex min-h-11 items-center justify-center gap-2 rounded-xl text-sm font-semibold transition ${mode === "join" ? "bg-surface text-primary shadow-sm" : "text-ink-muted"}`}><KeyRound className="size-4" /> 用邀请加入</button>
      </div>
      <div className="paper-panel mt-4 p-5 sm:p-7">
        {mode === "create" ? (
          <>
            <label htmlFor="space-name" className="field-label">我们的空间叫什么</label>
            <Input id="space-name" value={name} onChange={(event) => setName(event.target.value)} maxLength={30} placeholder="我们的厨房" />
            <p className="field-hint">以后可以随时改名。默认叫「我们的厨房」。</p>
          </>
        ) : (
          <>
            <label htmlFor="invite-code" className="field-label">邀请码或邀请链接</label>
            <Input id="invite-code" value={invite} onChange={(event) => setInvite(event.target.value)} placeholder="粘贴对方发来的整段邀请" />
            <p className="field-hint">邀请七天内有效，只能加入一个两人的空间。</p>
          </>
        )}
        {error && <div role="alert" className="mt-4 rounded-xl border border-danger/20 bg-[#fff3f0] px-3.5 py-3 text-sm text-danger">{error}</div>}
        <Button className="mt-6 w-full" loading={busy} onClick={submit}>
          {mode === "create" ? "开火，开始记菜" : "加入这间厨房"}
        </Button>
      </div>
    </div>
  );
}
