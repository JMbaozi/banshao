import { useQueryClient } from "@tanstack/react-query";
import { HeartHandshake, ShieldCheck } from "lucide-react";
import { useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { useAuth } from "../app/auth";
import { useToast } from "../app/toast";
import { Brand, Button } from "../components/ui";
import { api, ApiError } from "../lib/api/client";
import type { SpaceDetail } from "../lib/api/types";

export function InvitePage() {
  const { token = "" } = useParams();
  const { refresh, setActiveSpace } = useAuth();
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const { showToast } = useToast();
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const accept = async () => {
    setBusy(true);
    setError("");
    try {
      const space = await api<SpaceDetail>("/invites/accept", {
        method: "POST",
        body: JSON.stringify({ token })
      });
      await queryClient.invalidateQueries({ queryKey: ["me"] });
      await refresh();
      setActiveSpace(space.id);
      showToast("欢迎加入，今晚一起开火。");
      navigate("/", { replace: true });
    } catch (caught) {
      setError(caught instanceof ApiError ? caught.message : "邀请暂时无法接受。");
    } finally {
      setBusy(false);
    }
  };
  return (
    <div className="mx-auto flex min-h-screen max-w-lg flex-col items-center justify-center px-5 py-12">
      <Brand />
      <div className="paper-panel mt-8 w-full p-7 text-center sm:p-9">
        <div className="mx-auto grid size-16 place-items-center rounded-full bg-primary-soft text-primary"><HeartHandshake className="size-8" /></div>
        <p className="eyebrow mt-5">一封厨房邀请</p>
        <h1 className="display-title mt-2 text-3xl">有人留了一个位置给你</h1>
        <p className="mt-3 text-sm leading-relaxed text-ink-muted">接受后，你们会一起维护同一份私房菜单，各自记录真实的试吃感受。</p>
        {error && <div role="alert" className="mt-5 rounded-xl border border-danger/20 bg-[#fff3f0] px-3.5 py-3 text-sm text-danger">{error}</div>}
        <Button className="mt-6 w-full" loading={busy} onClick={accept}>接受邀请，一起开火</Button>
        <p className="mt-4 flex items-center justify-center gap-1.5 text-xs text-ink-muted"><ShieldCheck className="size-3.5" /> 菜单只对空间里的成员可见</p>
      </div>
    </div>
  );
}
