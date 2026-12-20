import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Check, Copy, Crown, Link2, LogOut, Pencil, RefreshCw, Trash2, UserPlus, UsersRound } from "lucide-react";
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../app/auth";
import { useToast } from "../app/toast";
import { Avatar, Button, ConfirmDialog, ErrorState, Input, LoadingBlock, PageIntro } from "../components/ui";
import { api, ApiError } from "../lib/api/client";
import type { SpaceDetail } from "../lib/api/types";
import { formatDate } from "../lib/utils";

interface InviteResult {
  token: string;
  invite_url: string;
  expires_at: string;
}

export function SpaceSettingsPage() {
  const { activeSpace, data, refresh } = useAuth();
  const spaceId = activeSpace!.id;
  const user = data!.user;
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { showToast } = useToast();
  const [name, setName] = useState("");
  const [editing, setEditing] = useState(false);
  const [invite, setInvite] = useState<InviteResult | null>(null);
  const [confirmName, setConfirmName] = useState("");
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [leaveOpen, setLeaveOpen] = useState(false);
  const query = useQuery({
    queryKey: ["space", spaceId],
    queryFn: () => api<SpaceDetail>(`/spaces/${spaceId}`),
    staleTime: 60_000
  });
  const rename = useMutation({
    mutationFn: () => api<SpaceDetail>(`/spaces/${spaceId}`, { method: "PATCH", body: JSON.stringify({ name: name.trim() }) }),
    onSuccess: async () => {
      setEditing(false);
      await refresh();
      await queryClient.invalidateQueries({ queryKey: ["space", spaceId] });
      showToast("空间名字已经改好。");
    },
    onError: (caught) => showToast(caught instanceof ApiError ? caught.message : "改名没有成功。", "error")
  });
  const generateInvite = useMutation({
    mutationFn: () => api<InviteResult>(`/spaces/${spaceId}/invites`, { method: "POST" }),
    onSuccess: (result) => {
      setInvite(result);
      showToast("新邀请已经生成，旧邀请自动失效。");
    },
    onError: (caught) => showToast(caught instanceof ApiError ? caught.message : "邀请没有生成成功。", "error")
  });
  const leave = useMutation({
    mutationFn: () => api(`/spaces/${spaceId}/members/me`, { method: "DELETE" }),
    onSuccess: async () => {
      setLeaveOpen(false);
      await refresh();
      queryClient.removeQueries({ queryKey: ["space", spaceId] });
      showToast("已经离开这间厨房，你的试吃记录也已移除。");
      navigate("/", { replace: true });
    },
    onError: (caught) => showToast(caught instanceof ApiError ? caught.message : "暂时无法离开空间。", "error")
  });
  const remove = useMutation({
    mutationFn: () => api(`/spaces/${spaceId}`, { method: "DELETE", body: JSON.stringify({ confirm_name: confirmName }) }),
    onSuccess: async () => {
      setDeleteOpen(false);
      queryClient.clear();
      await refresh();
      showToast("空间已经删除。");
      navigate("/", { replace: true });
    },
    onError: (caught) => showToast(caught instanceof ApiError ? caught.message : "空间没有删除成功。", "error")
  });
  if (query.isPending) return <div className="space-y-5"><LoadingBlock /><LoadingBlock lines={4} /></div>;
  if (query.isError) return <ErrorState message="空间信息暂时打不开。" onRetry={() => query.refetch()} />;
  const space = query.data;
  const isOwner = space.owner_id === user.id;
  const copyInvite = async () => {
    if (!invite) return;
    try {
      await navigator.clipboard.writeText(invite.invite_url);
      showToast("邀请链接已复制，发给另一位饭搭子吧。");
    } catch {
      showToast("浏览器没有允许复制，请手动选中链接复制。", "error");
    }
  };
  return (
    <div>
      <PageIntro eyebrow="我们" title="空间与邀请" description="一份菜单，两个席位。这里管理你们共同的小厨房。" />
      <div className="mb-5 inline-flex rounded-full bg-surface-muted p-1">
        <Link to="/settings/space" className="rounded-full bg-surface px-4 py-2 text-sm font-bold text-primary shadow-sm">空间与成员</Link>
        <Link to="/settings/account" className="rounded-full px-4 py-2 text-sm font-semibold text-ink-muted">账号设置</Link>
      </div>
      <div className="grid gap-5 lg:grid-cols-[1fr_.72fr]">
        <div className="space-y-5">
          <section className="card p-5 sm:p-6">
            <div className="flex items-start justify-between gap-3">
              <div><p className="eyebrow mb-1">在我们的菜单上</p><h2 className="display-title text-2xl">{space.name}</h2><p className="mt-1 text-xs text-ink-muted">创建于 {formatDate(space.created_at, "yyyy年M月d日")}</p></div>
              {isOwner && !editing && <Button variant="secondary" size="sm" icon={Pencil} onClick={() => { setName(space.name); setEditing(true); }}>改名</Button>}
            </div>
            {editing && (
              <div className="mt-4 flex flex-col gap-2 sm:flex-row">
                <Input value={name} onChange={(event) => setName(event.target.value)} maxLength={30} aria-label="空间新名字" />
                <Button loading={rename.isPending} disabled={!name.trim()} onClick={() => rename.mutate()}>保存名字</Button>
                <Button variant="ghost" onClick={() => setEditing(false)}>取消</Button>
              </div>
            )}
          </section>
          <section className="card p-5 sm:p-6">
            <div className="mb-4 flex items-center justify-between"><div><h2 className="display-title text-xl">这间厨房的成员</h2><p className="mt-1 text-xs text-ink-muted">最多两个人，各自保留自己的评分。</p></div><span className="rounded-full bg-surface-muted px-3 py-1 font-mono text-xs font-bold">{space.member_count} / 2</span></div>
            <div className="grid gap-3 sm:grid-cols-2">
              {space.members.map((member) => (
                <article key={member.user_id} className="flex items-center gap-3 rounded-[var(--radius-md)] border border-line p-3.5">
                  <Avatar nickname={member.nickname} className="size-11" />
                  <div className="min-w-0 flex-1"><p className="truncate text-sm font-bold">{member.nickname}{member.user_id === user.id ? "（我）" : ""}</p><p className="truncate text-xs text-ink-muted">{member.email}</p><p className="mt-1 flex items-center gap-1 text-[11px] font-semibold text-primary">{member.role === "owner" ? <Crown className="size-3" /> : <UsersRound className="size-3" />}{member.role === "owner" ? "厨房创建者" : "一起做饭的人"}</p></div>
                </article>
              ))}
              {Array.from({ length: Math.max(0, 2 - space.members.length) }).map((_, index) => (
                <div key={index} className="flex min-h-[86px] items-center justify-center gap-2 rounded-[var(--radius-md)] border border-dashed border-line bg-surface-muted/40 text-xs text-ink-muted"><UserPlus className="size-4" /> 另一个席位还空着</div>
              ))}
            </div>
          </section>
        </div>
        <div className="space-y-5">
          <section className="card p-5 sm:p-6">
            <div className="mb-3 grid size-10 place-items-center rounded-full bg-primary-soft text-primary"><Link2 className="size-5" /></div>
            <h2 className="display-title text-xl">邀请另一位饭搭子</h2>
            {space.member_count >= 2 ? (
              <p className="mt-2 text-sm leading-relaxed text-ink-muted">两个席位都坐满了。想换人时，需要现有成员先离开，或由创建者删除空间。</p>
            ) : !isOwner ? (
              <p className="mt-2 text-sm leading-relaxed text-ink-muted">只有空间创建者可以生成邀请。让 TA 来「我们」里点一下就好。</p>
            ) : (
              <>
                <p className="mt-2 text-sm leading-relaxed text-ink-muted">邀请七天内有效、只能使用一次。重新生成后，旧链接会立刻失效。</p>
                {invite ? (
                  <div className="mt-4 rounded-[var(--radius-md)] bg-[#fbf5e9] p-3.5">
                    <p className="mb-2 flex items-center gap-1 text-xs font-bold text-herb"><Check className="size-3.5" /> 新邀请已生成</p>
                    <p className="break-all rounded-lg border border-line bg-surface px-3 py-2 font-mono text-[11px] leading-relaxed text-ink">{invite.invite_url}</p>
                    <p className="mt-2 text-[11px] text-ink-muted">有效期至 {formatDate(invite.expires_at, "M月d日 HH:mm")}，关闭后不会再次显示明文。</p>
                    <Button className="mt-3 w-full" icon={Copy} onClick={copyInvite}>复制邀请链接</Button>
                  </div>
                ) : (
                  <Button className="mt-4 w-full" icon={RefreshCw} loading={generateInvite.isPending} onClick={() => generateInvite.mutate()}>生成一次性邀请</Button>
                )}
              </>
            )}
          </section>
          <section className="card border-danger/20 p-5 sm:p-6">
            <h2 className="display-title text-lg">{isOwner ? "删除这间厨房" : "离开这间厨房"}</h2>
            {isOwner ? (
              <>
                <p className="mt-2 text-xs leading-relaxed text-ink-muted">会永久删除空间里的菜品、版本、试吃、烹饪记录和图片，无法恢复。建议先完成备份。</p>
                <Input value={confirmName} onChange={(event) => setConfirmName(event.target.value)} placeholder={`输入「${space.name}」确认`} className="mt-3" aria-label="输入空间名确认删除" />
                <Button variant="danger" size="sm" icon={Trash2} className="mt-3" disabled={confirmName !== space.name} onClick={() => setDeleteOpen(true)}>删除空间</Button>
              </>
            ) : (
              <>
                <p className="mt-2 text-xs leading-relaxed text-ink-muted">离开后，你在这个空间里的试吃评分会被删除；你创建的菜品、版本和烹饪记录会留下。</p>
                <Button variant="danger" size="sm" icon={LogOut} className="mt-3" onClick={() => setLeaveOpen(true)}>离开空间</Button>
              </>
            )}
          </section>
        </div>
      </div>
      <ConfirmDialog open={deleteOpen} title="真的要删除吗？" description={`「${space.name}」里的所有内容都会永久消失，包括图片与两位成员的记录。`} confirmLabel="永久删除" danger onClose={() => setDeleteOpen(false)} onConfirm={() => remove.mutate()} />
      <ConfirmDialog open={leaveOpen} title="离开这间厨房？" description="你的试吃评分会被删除，菜品和版本会留给另一位成员。之后需要新的邀请才能再次加入。" confirmLabel="确认离开" danger onClose={() => setLeaveOpen(false)} onConfirm={() => leave.mutate()} />
    </div>
  );
}
