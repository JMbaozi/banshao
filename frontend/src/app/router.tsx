import { lazy, Suspense, type ReactNode } from "react";
import { createBrowserRouter, Navigate, Outlet, useLocation, useRouteError } from "react-router-dom";
import { Brand, ErrorState } from "../components/ui";
import { useAuth } from "./auth";
import { AppLayout } from "./layouts/AppLayout";
import { AuthLayout } from "./layouts/AuthLayout";

const LoginPage = lazy(() => import("../pages/LoginPage").then((module) => ({ default: module.LoginPage })));
const RegisterPage = lazy(() => import("../pages/RegisterPage").then((module) => ({ default: module.RegisterPage })));
const OnboardingPage = lazy(() => import("../pages/OnboardingPage").then((module) => ({ default: module.OnboardingPage })));
const InvitePage = lazy(() => import("../pages/InvitePage").then((module) => ({ default: module.InvitePage })));
const HomePage = lazy(() => import("../pages/HomePage").then((module) => ({ default: module.HomePage })));
const MenuPage = lazy(() => import("../pages/MenuPage").then((module) => ({ default: module.MenuPage })));
const TonightPage = lazy(() => import("../pages/TonightPage").then((module) => ({ default: module.TonightPage })));
const DishDetailPage = lazy(() => import("../pages/DishDetailPage").then((module) => ({ default: module.DishDetailPage })));
const DishCreatePage = lazy(() => import("../pages/DishCreatePage").then((module) => ({ default: module.DishCreatePage })));
const VersionEditorPage = lazy(() => import("../pages/VersionEditorPage").then((module) => ({ default: module.VersionEditorPage })));
const SpaceSettingsPage = lazy(() => import("../pages/SpaceSettingsPage").then((module) => ({ default: module.SpaceSettingsPage })));
const AccountSettingsPage = lazy(() => import("../pages/AccountSettingsPage").then((module) => ({ default: module.AccountSettingsPage })));
const NotFoundPage = lazy(() => import("../pages/NotFoundPage").then((module) => ({ default: module.NotFoundPage })));

function PageFallback() {
  return (
    <div className="flex min-h-[55vh] flex-col items-center justify-center gap-4 text-primary">
      <Brand compact />
      <div className="h-1.5 w-24 overflow-hidden rounded-full bg-surface-muted"><div className="h-full w-1/2 animate-pulse rounded-full bg-primary/60" /></div>
      <span className="text-xs text-ink-muted">菜单正在翻页…</span>
    </div>
  );
}

function Lazy({ children }: { children: ReactNode }) {
  return <Suspense fallback={<PageFallback />}>{children}</Suspense>;
}

function RequireAuth() {
  const { data, loading } = useAuth();
  const location = useLocation();
  if (loading) return <div className="grid min-h-screen place-items-center"><PageFallback /></div>;
  if (!data) {
    const returnTo = `${location.pathname}${location.search}`;
    return <Navigate to={`/login${returnTo !== "/" ? `?returnTo=${encodeURIComponent(returnTo)}` : ""}`} replace />;
  }
  return <Outlet />;
}

function RequireSpace() {
  const { data } = useAuth();
  if (!data?.spaces.length) return <Navigate to="/onboarding" replace />;
  return <Outlet />;
}

function GuestOnly() {
  const { data, loading } = useAuth();
  if (loading) return <div className="grid min-h-screen place-items-center"><PageFallback /></div>;
  if (data) return <Navigate to={data.spaces.length ? "/" : "/onboarding"} replace />;
  return <Outlet />;
}

function RouteError() {
  const error = useRouteError();
  const message = error instanceof Error ? error.message : "页面遇到了一点意外。";
  return <div className="mx-auto max-w-lg px-5 py-20"><ErrorState title="菜单翻到一半卡住了" message={message} onRetry={() => window.location.reload()} /></div>;
}

export const router = createBrowserRouter([
  {
    errorElement: <RouteError />,
    children: [
      {
        element: <GuestOnly />,
        children: [
          {
            element: <AuthLayout />,
            children: [
              { path: "/login", element: <Lazy><LoginPage /></Lazy> },
              { path: "/register", element: <Lazy><RegisterPage /></Lazy> }
            ]
          }
        ]
      },
      {
        element: <RequireAuth />,
        children: [
          { path: "/onboarding", element: <Lazy><OnboardingPage /></Lazy> },
          {
            path: "/invite/:token",
            element: <Suspense fallback={<PageFallback />}><InvitePage /></Suspense>
          },
          {
            element: <RequireSpace />,
            children: [
              {
                element: <AppLayout />,
                children: [
                  { path: "/", element: <Lazy><HomePage /></Lazy> },
                  { path: "/menu", element: <Lazy><MenuPage /></Lazy> },
                  { path: "/tonight", element: <Lazy><TonightPage /></Lazy> },
                  { path: "/dishes/new", element: <Lazy><DishCreatePage /></Lazy> },
                  { path: "/dishes/:dishId", element: <Lazy><DishDetailPage /></Lazy> },
                  { path: "/dishes/:dishId/versions/new", element: <Lazy><VersionEditorPage /></Lazy> },
                  { path: "/dishes/:dishId/versions/:versionId/edit", element: <Lazy><VersionEditorPage /></Lazy> },
                  { path: "/settings/space", element: <Lazy><SpaceSettingsPage /></Lazy> },
                  { path: "/settings/account", element: <Lazy><AccountSettingsPage /></Lazy> },
                  { path: "*", element: <Lazy><NotFoundPage /></Lazy> }
                ]
              }
            ]
          }
        ]
      }
    ]
  }
]);
