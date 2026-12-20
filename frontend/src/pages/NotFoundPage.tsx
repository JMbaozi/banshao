import { Compass } from "lucide-react";
import { Link } from "react-router-dom";
import { Brand } from "../components/ui";

export function NotFoundPage() {
  return (
    <div className="mx-auto flex min-h-screen max-w-lg flex-col items-center justify-center px-5 text-center">
      <Brand />
      <div className="paper-panel mt-8 w-full p-8">
        <Compass className="mx-auto size-9 text-primary" />
        <p className="eyebrow mt-4">404 · 走错厨房了</p>
        <h1 className="display-title mt-2 text-3xl">这一页不在菜单上</h1>
        <p className="mt-3 text-sm leading-relaxed text-ink-muted">链接可能写错了，或者这道菜已经被收起来。回到首页重新找找。</p>
        <Link to="/" className="btn btn-primary mt-6 w-full">回到首页</Link>
      </div>
    </div>
  );
}
