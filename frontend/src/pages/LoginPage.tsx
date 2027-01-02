import { zodResolver } from "@hookform/resolvers/zod";
import { useQueryClient } from "@tanstack/react-query";
import { Download, Eye, EyeOff, LogIn, Smartphone } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { z } from "zod";
import { api, ApiError } from "../lib/api/client";
import type { MeResponse } from "../lib/api/types";
import { safeReturnTo } from "../lib/utils";
import { Button, Input } from "../components/ui";

const schema = z.object({
  email: z.email("请输入有效的邮箱地址"),
  password: z.string().min(1, "请输入密码")
});
type FormValues = z.infer<typeof schema>;

export function LoginPage() {
  const [showPassword, setShowPassword] = useState(false);
  const [serverError, setServerError] = useState("");
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const returnTo = safeReturnTo(searchParams.get("returnTo"));
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting }
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { email: "", password: "" }
  });

  const onSubmit = handleSubmit(async (values) => {
    setServerError("");
    try {
      const data = await api<MeResponse>("/auth/login", {
        method: "POST",
        body: JSON.stringify(values)
      });
      queryClient.setQueryData(["me"], data);
      navigate(
        data.spaces.length || returnTo.startsWith("/invite/") ? returnTo : "/onboarding",
        { replace: true }
      );
    } catch (error) {
      setServerError(error instanceof ApiError ? error.message : "登录没有成功，请稍后再试。");
    }
  });

  return (
    <div>
      <p className="eyebrow mb-3">欢迎回家</p>
      <h1 className="display-title text-4xl">回到我们的厨房</h1>
      <p className="mt-3 text-sm leading-relaxed text-ink-muted">登录后继续记录下一勺调整。</p>
      <form className="mt-8 space-y-5" onSubmit={onSubmit} noValidate>
        <div>
          <label htmlFor="email" className="field-label">邮箱</label>
          <Input
            id="email"
            type="email"
            autoComplete="email"
            placeholder="you@example.com"
            aria-invalid={Boolean(errors.email)}
            aria-describedby={errors.email ? "email-error" : undefined}
            {...register("email")}
          />
          {errors.email && <p id="email-error" className="field-error">{errors.email.message}</p>}
        </div>
        <div>
          <div className="flex items-center justify-between">
            <label htmlFor="password" className="field-label">密码</label>
          </div>
          <div className="relative">
            <Input
              id="password"
              type={showPassword ? "text" : "password"}
              autoComplete="current-password"
              placeholder="至少 8 位"
              className="pr-12"
              aria-invalid={Boolean(errors.password)}
              aria-describedby={errors.password ? "password-error" : undefined}
              {...register("password")}
            />
            <button
              type="button"
              onClick={() => setShowPassword((value) => !value)}
              className="absolute right-1 top-1/2 grid size-10 -translate-y-1/2 place-items-center rounded-full text-ink-muted hover:bg-surface-muted"
              aria-label={showPassword ? "隐藏密码" : "显示密码"}
            >
              {showPassword ? <EyeOff className="size-4" /> : <Eye className="size-4" />}
            </button>
          </div>
          {errors.password && <p id="password-error" className="field-error">{errors.password.message}</p>}
        </div>
        {serverError && (
          <div role="alert" className="rounded-xl border border-danger/20 bg-[#fff3f0] px-3.5 py-3 text-sm text-danger">
            {serverError}
          </div>
        )}
        <Button type="submit" loading={isSubmitting} icon={LogIn} className="w-full">
          登录
        </Button>
      </form>
      <p className="mt-7 text-center text-sm text-ink-muted">
        还没有账号？
        <Link
          to={`/register${returnTo !== "/" ? `?returnTo=${encodeURIComponent(returnTo)}` : ""}`}
          className="ml-1 font-semibold text-primary hover:text-primary-hover"
        >
          先开一间我们的厨房
        </Link>
      </p>
      <div className="mt-7 border-t border-line pt-5">
        <a
          href="https://github.com/JMbaozi/banshao/releases/download/android-v0.2.0/banshao-android-v0.2.0.apk"
          download
          className="group flex items-center gap-3 rounded-[var(--radius-md)] border border-line bg-surface/80 px-4 py-3 transition hover:border-primary/40 hover:bg-surface hover:shadow-[var(--shadow-card)]"
        >
          <span className="grid size-14 shrink-0 place-items-center rounded-2xl bg-[#e8f0e2] text-herb">
            <Smartphone className="size-6" />
          </span>
          <span className="min-w-0 flex-1">
            <strong className="flex items-center gap-1.5 text-sm text-ink">
              下载 Android 正式版
              <span className="rounded-full bg-primary-soft px-2 py-0.5 text-[10px] font-bold text-primary">
                v0.2.0
              </span>
            </strong>
            <span className="mt-0.5 block text-xs leading-relaxed text-ink-muted">
              Android 14 及以上 · 功能完整版 · 正式签名
            </span>
          </span>
          <Download className="size-4 shrink-0 text-primary transition group-hover:translate-y-0.5" />
        </a>
        <p className="mt-2 text-center text-[11px] leading-relaxed text-ink-muted">
          原生客户端已覆盖菜单、版本、图片、双人试吃、空间与烹饪记录；登录后连接同一个半勺厨房。
        </p>
      </div>
    </div>
  );
}
