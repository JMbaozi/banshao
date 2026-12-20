import { zodResolver } from "@hookform/resolvers/zod";
import { useQueryClient } from "@tanstack/react-query";
import { ArrowRight } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { z } from "zod";
import { Button, Input } from "../components/ui";
import { api, ApiError } from "../lib/api/client";
import type { MeResponse } from "../lib/api/types";
import { safeReturnTo } from "../lib/utils";

const schema = z.object({
  nickname: z.string().trim().min(1, "给自己起个昵称").max(24, "昵称最多 24 个字"),
  email: z.email("请输入有效的邮箱地址"),
  password: z.string().min(8, "密码至少 8 位").max(128, "密码太长了")
});
type FormValues = z.infer<typeof schema>;

export function RegisterPage() {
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
    defaultValues: { nickname: "", email: "", password: "" }
  });
  const onSubmit = handleSubmit(async (values) => {
    setServerError("");
    try {
      const data = await api<MeResponse>("/auth/register", {
        method: "POST",
        body: JSON.stringify(values)
      });
      queryClient.setQueryData(["me"], data);
      navigate(returnTo !== "/" ? returnTo : "/onboarding", { replace: true });
    } catch (error) {
      setServerError(error instanceof ApiError ? error.message : "注册没有成功，请稍后再试。");
    }
  });
  return (
    <div>
      <p className="eyebrow mb-3">从第一道菜开始</p>
      <h1 className="display-title text-4xl">开一间两个人的厨房</h1>
      <p className="mt-3 text-sm leading-relaxed text-ink-muted">不用先想好全部菜谱，记下一道就是开始。</p>
      <form className="mt-8 space-y-5" onSubmit={onSubmit} noValidate>
        <div>
          <label htmlFor="nickname" className="field-label">怎么称呼你</label>
          <Input id="nickname" autoComplete="nickname" placeholder="例如：小半" aria-invalid={Boolean(errors.nickname)} {...register("nickname")} />
          {errors.nickname && <p className="field-error">{errors.nickname.message}</p>}
        </div>
        <div>
          <label htmlFor="email" className="field-label">邮箱</label>
          <Input id="email" type="email" autoComplete="email" placeholder="you@example.com" aria-invalid={Boolean(errors.email)} {...register("email")} />
          {errors.email && <p className="field-error">{errors.email.message}</p>}
        </div>
        <div>
          <label htmlFor="password" className="field-label">密码</label>
          <Input id="password" type="password" autoComplete="new-password" placeholder="至少 8 位，不用复杂符号" aria-invalid={Boolean(errors.password)} {...register("password")} />
          <p className="field-hint">不强制大小写和特殊字符，够长就可以。</p>
          {errors.password && <p className="field-error">{errors.password.message}</p>}
        </div>
        {serverError && <div role="alert" className="rounded-xl border border-danger/20 bg-[#fff3f0] px-3.5 py-3 text-sm text-danger">{serverError}</div>}
        <Button type="submit" loading={isSubmitting} icon={ArrowRight} className="w-full">创建账号</Button>
      </form>
      <p className="mt-7 text-center text-sm text-ink-muted">
        已经有账号？
        <Link to={`/login${returnTo !== "/" ? `?returnTo=${encodeURIComponent(returnTo)}` : ""}`} className="ml-1 font-semibold text-primary hover:text-primary-hover">直接登录</Link>
      </p>
    </div>
  );
}
