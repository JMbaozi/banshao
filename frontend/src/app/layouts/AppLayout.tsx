import {
  ChefHat,
  Home,
  Menu as MenuIcon,
  Plus,
  Settings,
  Sparkles,
  UserRound,
  WifiOff
} from "lucide-react";
import { useEffect, useState } from "react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../auth";
import { Avatar, Brand } from "../../components/ui";
import { cn } from "../../lib/utils";

const primaryNav = [
  { to: "/", label: "首页", icon: Home, end: true },
  { to: "/menu", label: "菜单", icon: MenuIcon },
  { to: "/tonight", label: "今晚吃什么", icon: Sparkles },
  { to: "/dishes/new", label: "记一笔", icon: Plus },
  { to: "/settings/space", label: "我们", icon: Settings }
];

function SpaceSwitcher({ compact = false }: { compact?: boolean }) {
  const { data, activeSpace, setActiveSpace } = useAuth();
  const navigate = useNavigate();
  if (!activeSpace) return null;
  return (
    <label className={cn("relative block", compact ? "max-w-40" : "w-full")}>
      <span className="sr-only">切换空间</span>
      <select
        value={activeSpace.id}
        onChange={(event) => {
          setActiveSpace(event.target.value);
          navigate("/");
        }}
        className={cn(
          "w-full appearance-none rounded-full border border-line bg-surface-muted py-2 pl-3.5 pr-8 text-sm font-semibold text-ink outline-none focus:border-primary",
          compact ? "max-w-40" : ""
        )}
      >
        {data?.spaces.map((space) => (
          <option key={space.id} value={space.id}>
            {space.name}
          </option>
        ))}
      </select>
      <span className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-[10px] text-ink-muted">
        ▾
      </span>
    </label>
  );
}

export function AppLayout() {
  const { data, activeSpace } = useAuth();
  const location = useLocation();
  const [online, setOnline] = useState(navigator.onLine);
  useEffect(() => {
    const markOnline = () => setOnline(true);
    const markOffline = () => setOnline(false);
    window.addEventListener("online", markOnline);
    window.addEventListener("offline", markOffline);
    return () => {
      window.removeEventListener("online", markOnline);
      window.removeEventListener("offline", markOffline);
    };
  }, []);
  const me = data?.user;
  return (
    <div className="min-h-screen">
      {!online && (
        <div className="fixed inset-x-0 top-0 z-[110] flex items-center justify-center gap-2 bg-ink px-4 py-1.5 text-xs font-medium text-white">
          <WifiOff className="size-3.5" /> 现在离线了，可以继续写草稿，恢复网络后再保存
        </div>
      )}
      <aside className="fixed inset-y-0 left-0 z-40 hidden w-[232px] flex-col border-r border-line bg-surface/95 px-4 py-6 backdrop-blur lg:flex">
        <div className="px-2">
          <Brand />
          <p className="mt-2 text-[11px] tracking-wide text-ink-muted">把每道菜，做成我们的版本。</p>
        </div>
        <div className="mt-7">
          <SpaceSwitcher />
        </div>
        <nav className="mt-6 flex flex-col gap-1.5" aria-label="主导航">
          {primaryNav.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) => cn("nav-item", isActive && "nav-item-active")}
              >
                <Icon className="size-[18px]" strokeWidth={2} />
                {item.label}
              </NavLink>
            );
          })}
        </nav>
        <div className="mt-auto">
          <NavLink
            to="/settings/account"
            className="flex items-center gap-3 rounded-[var(--radius-md)] p-2 transition hover:bg-surface-muted"
          >
            <Avatar nickname={me?.nickname ?? "勺"} />
            <div className="min-w-0">
              <p className="truncate text-sm font-bold text-ink">{me?.nickname}</p>
              <p className="truncate text-[11px] text-ink-muted">账号与偏好</p>
            </div>
          </NavLink>
        </div>
      </aside>

      <header className="sticky top-0 z-30 border-b border-line bg-bg/90 px-4 py-3 backdrop-blur lg:hidden">
        <div className="mx-auto flex max-w-3xl items-center justify-between gap-3">
          <Brand compact />
          <div className="flex min-w-0 items-center gap-2">
            <SpaceSwitcher compact />
            <NavLink
              to="/settings/account"
              aria-label="账号设置"
              className="grid size-10 shrink-0 place-items-center rounded-full text-ink-muted hover:bg-surface-muted"
            >
              <UserRound className="size-5" />
            </NavLink>
          </div>
        </div>
      </header>

      <main className="pb-28 lg:pb-12 lg:pl-[232px]">
        <div className="mx-auto w-full max-w-[1120px] px-5 py-7 sm:px-7 lg:px-10 lg:py-10">
          {activeSpace ? (
            <Outlet />
          ) : (
            <div className="card p-8 text-center">
              <ChefHat className="mx-auto mb-3 size-8 text-primary" />
              <p>还没有选择空间。</p>
            </div>
          )}
        </div>
      </main>

      <nav
        className="safe-bottom fixed inset-x-0 bottom-0 z-40 grid grid-cols-4 border-t border-line bg-surface/95 px-2 pt-1.5 shadow-[var(--shadow-float)] backdrop-blur md:hidden"
        aria-label="移动端导航"
      >
        {[
          { to: "/", label: "首页", icon: Home, end: true },
          { to: "/menu", label: "菜单", icon: MenuIcon },
          { to: "/dishes/new", label: "记一笔", icon: Plus, primary: true },
          { to: "/settings/space", label: "我们", icon: Settings }
        ].map((item) => {
          const Icon = item.icon;
          const active =
            item.to === "/dishes/new"
              ? location.pathname === "/dishes/new"
              : item.end
                ? location.pathname === "/"
                : location.pathname.startsWith(item.to);
          return (
            <NavLink
              key={item.to}
              to={item.to}
              className="relative flex min-h-14 flex-col items-center justify-center gap-0.5 text-[11px] font-semibold"
            >
              <span
                className={cn(
                  "grid place-items-center rounded-full transition",
                  item.primary
                    ? "-mt-6 size-12 bg-primary text-white shadow-[0_8px_18px_rgba(180,67,37,0.28)]"
                    : "size-8",
                  !item.primary && active ? "bg-primary-soft text-primary" : !item.primary ? "text-ink-muted" : ""
                )}
              >
                <Icon className={item.primary ? "size-5" : "size-[19px]"} />
              </span>
              <span className={active && !item.primary ? "text-primary" : "text-ink-muted"}>{item.label}</span>
            </NavLink>
          );
        })}
      </nav>
    </div>
  );
}
