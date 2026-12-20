import { useMutation, useQueryClient } from "@tanstack/react-query";
import { KeyRound, LogOut, Save, ShieldCheck, UserRound } from "lucide-react";
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../app/auth";
import { useToast } from "../app/toast";
import { Avatar, Button, Input, PageIntro } from "../components/ui";
import { api, ApiError } from "../lib/api/client";

export function AccountSettingsPage() {
  const { data, refresh, clearAuth } = useAuth();
  const user = data!.user;
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { showToast } = useToast();
  const [nickname, setNickname] = useState(user.nickname);
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [passwordError, setPasswordError] = useState("");
  const profile = useMutation({
    mutationFn: () => api("/auth/me", { method: "PATCH", body: JSON.stringify({ nickname: nickname.trim() }) }),
    onSuccess: async () => {
      await refresh();
      for (const key of [["overview"], ["dish"]]) void queryClient.invalidateQueries({ queryKey: key });
      showToast("昵称已经更新。");
    },
    onError: (caught) => showToast(caught instanceof ApiError ? caught.message : "昵称没有保存成功。", "error")
  });
  const password = useMutation({
    mutationFn: () => api("/auth/change-password", { method: "POST", body: JSON.stringify({ current_password: currentPassword, new_password: newPassword }) }),
    onSuccess: () => {
      setCurrentPassword("");
      setNewPassword("");
      setPasswordError("");
      showToast("密码已更新，其他设备上的登录已经退出。");
    },
    onError: (caught) => setPasswordError(caught instanceof ApiError ? caught.message : "密码没有修改成功。")
  });
  const logout = useMutation({
    mutationFn: () => api("/auth/logout", { method: "POST" }),
    onSettled: () => {
      clearAuth();
      navigate("/login", { replace: true });
    }
  });
  const changePassword = () => {
    if (newPassword.length < 8) {
      setPasswordError("新密码至少 8 位，不用复杂符号也可以。");
      return;
    }
    setPasswordError("");
    password.mutate();
  };
  return (
    <div>
      <PageIntro eyebrow="账号" title="关于我的这一半" description="管理显示给对方的称呼、邮箱和登录密码。" />
      <div className="mb-5 inline-flex rounded-full bg-surface-muted p-1">
        <Link to="/settings/space" className="rounded-full px-4 py-2 text-sm font-semibold text-ink-muted">空间与成员</Link>
        <Link to="/settings/account" className="rounded-full bg-surface px-4 py-2 text-sm font-bold text-primary shadow-sm">账号设置</Link>
      </div>
      <div className="grid gap-5 lg:grid-cols-[.72fr_1fr]">
        <section className="card flex flex-col items-center p-6 text-center">
          <Avatar nickname={user.nickname} className="size-20 text-2xl" />
          <h2 className="display-title mt-4 text-2xl">{user.nickname}</h2>
          <p className="mt-1 break-all text-sm text-ink-muted">{user.email}</p>
          <div className="mt-4 inline-flex items-center gap-1.5 rounded-full bg-[#e8f0e2] px-3 py-1 text-xs font-semibold text-herb"><ShieldCheck className="size-3.5" /> 已通过邮箱密码登录</div>
          <Button variant="secondary" icon={LogOut} loading={logout.isPending} className="mt-6 w-full" onClick={() => logout.mutate()}>退出当前账号</Button>
        </section>
        <div className="space-y-5">
          <section className="card p-5 sm:p-6">
            <div className="mb-4 flex items-center gap-2"><UserRound className="size-5 text-primary" /><h2 className="display-title text-xl">昵称</h2></div>
            <label htmlFor="profile-nickname" className="field-label">对方在菜单和评分里看到的称呼</label>
            <div className="flex flex-col gap-2 sm:flex-row"><Input id="profile-nickname" value={nickname} onChange={(event) => setNickname(event.target.value)} maxLength={24} /><Button icon={Save} loading={profile.isPending} disabled={!nickname.trim() || nickname.trim() === user.nickname} onClick={() => profile.mutate()}>保存昵称</Button></div>
          </section>
          <section className="card p-5 sm:p-6">
            <div className="mb-4 flex items-center gap-2"><KeyRound className="size-5 text-primary" /><h2 className="display-title text-xl">修改密码</h2></div>
            <div className="grid gap-4 sm:grid-cols-2">
              <div><label htmlFor="current-password" className="field-label">当前密码</label><Input id="current-password" type="password" autoComplete="current-password" value={currentPassword} onChange={(event) => setCurrentPassword(event.target.value)} /></div>
              <div><label htmlFor="new-password" className="field-label">新密码</label><Input id="new-password" type="password" autoComplete="new-password" value={newPassword} onChange={(event) => setNewPassword(event.target.value)} placeholder="至少 8 位" /></div>
            </div>
            {passwordError && <p role="alert" className="field-error">{passwordError}</p>}
            <div className="mt-4 flex items-center justify-between gap-3"><p className="text-xs leading-relaxed text-ink-muted">修改后，其他设备上的会话会退出；这台设备会保持登录。</p><Button variant="secondary" loading={password.isPending} disabled={!currentPassword || !newPassword} onClick={changePassword}>更新密码</Button></div>
          </section>
        </div>
      </div>
    </div>
  );
}
