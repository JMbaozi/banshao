import { ArrowLeft, BookHeart, ClipboardList, Sparkles } from "lucide-react";
import { Link, Outlet } from "react-router-dom";
import { Brand } from "../../components/ui";

export function AuthLayout() {
  return (
    <div className="grid min-h-screen lg:grid-cols-[1.02fr_1fr]">
      <section className="relative hidden overflow-hidden bg-[#30231a] px-12 py-10 text-[#f7ead8] lg:flex lg:flex-col">
        <div className="absolute -right-24 top-20 size-80 rounded-full border-[60px] border-[#b44325]/35" />
        <div className="absolute -bottom-32 -left-20 size-96 rounded-full bg-[#e4ae4b]/10" />
        <div className="absolute bottom-28 right-16 h-36 w-24 rotate-[-8deg] rounded-sm bg-[#f3e2c8] p-3 text-[#4c3222] shadow-xl">
          <p className="font-display text-xs font-bold">今日菜单</p>
          <div className="my-2 h-px bg-[#b99d7c]" />
          <p className="font-display text-sm leading-relaxed">少放半勺糖，<br />多留一点下次。</p>
          <span className="absolute bottom-3 right-3 text-[10px] text-primary">v2</span>
        </div>
        <div className="relative z-10 flex items-center gap-3 text-[#f7ead8]">
          <span className="[&_span]:text-[#f7ead8]"><Brand /></span>
        </div>
        <div className="relative z-10 my-auto max-w-xl">
          <p className="mb-5 text-xs font-semibold tracking-[0.24em] text-[#e4ae4b]">两个人的自创菜单</p>
          <h1 className="display-title text-5xl leading-[1.2] xl:text-6xl">
            把每道菜，<br />做成<span className="text-[#e4ae4b]">我们的版本。</span>
          </h1>
          <p className="mt-6 max-w-md text-base leading-8 text-[#d7c4ad]">
            自创、改良、翻车、重做，都值得留下。下一次下厨时，不用再凭感觉重来。
          </p>
          <div className="mt-10 grid max-w-lg grid-cols-3 gap-3">
            {[
              { icon: ClipboardList, label: "30 秒记下" },
              { icon: BookHeart, label: "每次改良留版本" },
              { icon: Sparkles, label: "今晚不再纠结" }
            ].map((item) => (
              <div key={item.label} className="rounded-2xl border border-white/10 bg-white/5 p-3.5">
                <item.icon className="mb-2 size-5 text-[#e4ae4b]" />
                <span className="text-xs font-semibold text-[#f1e3cf]">{item.label}</span>
              </div>
            ))}
          </div>
        </div>
        <p className="relative z-10 text-xs text-[#a99987]">只记录我们改过的味道。</p>
      </section>
      <section className="relative flex min-h-screen items-center justify-center px-5 py-10 sm:px-8">
        <Link to="/login" className="absolute left-5 top-5 hidden items-center gap-2 text-sm text-ink-muted hover:text-primary sm:inline-flex">
          <ArrowLeft className="size-4" /> 回到半勺
        </Link>
        <div className="w-full max-w-md animate-rise">
          <div className="mb-8 lg:hidden"><Brand /></div>
          <Outlet />
        </div>
      </section>
    </div>
  );
}
