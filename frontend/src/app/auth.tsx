import { useQuery, useQueryClient } from "@tanstack/react-query";
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode
} from "react";
import { api } from "../lib/api/client";
import type { MeResponse, SpaceSummary } from "../lib/api/types";

interface AuthContextValue {
  data: MeResponse | null;
  loading: boolean;
  activeSpace: SpaceSummary | null;
  setActiveSpace: (spaceId: string) => void;
  refresh: () => Promise<void>;
  clearAuth: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);
const STORAGE_KEY = "banshao:activeSpaceId";

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [preferredSpaceId, setPreferredSpaceId] = useState(
    () => localStorage.getItem(STORAGE_KEY) ?? ""
  );
  const query = useQuery({
    queryKey: ["me"],
    queryFn: () => api<MeResponse>("/auth/me"),
    retry: false,
    staleTime: 5 * 60 * 1000
  });

  const clearAuth = useCallback(() => {
    void queryClient.cancelQueries(undefined, { revert: false });
    queryClient.setQueryData<MeResponse | null>(["me"], null);
    queryClient.removeQueries({
      predicate: (cachedQuery) => cachedQuery.queryKey[0] !== "me"
    });
  }, [queryClient]);

  useEffect(() => {
    const onUnauthorized = () => {
      clearAuth();
    };
    window.addEventListener("banshao:unauthorized", onUnauthorized);
    return () => window.removeEventListener("banshao:unauthorized", onUnauthorized);
  }, [clearAuth]);

  const data = query.data ?? null;
  const activeSpace = useMemo(() => {
    if (!data?.spaces.length) return null;
    return data.spaces.find((space) => space.id === preferredSpaceId) ?? data.spaces[0] ?? null;
  }, [data, preferredSpaceId]);

  const setActiveSpace = useCallback((spaceId: string) => {
    localStorage.setItem(STORAGE_KEY, spaceId);
    setPreferredSpaceId(spaceId);
  }, []);

  const refresh = useCallback(async () => {
    await queryClient.invalidateQueries({ queryKey: ["me"] });
  }, [queryClient]);

  const value = useMemo(
    () => ({
      data,
      loading: query.isPending,
      activeSpace,
      setActiveSpace,
      refresh,
      clearAuth
    }),
    [data, query.isPending, activeSpace, setActiveSpace, refresh, clearAuth]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const value = useContext(AuthContext);
  if (!value) throw new Error("useAuth must be used inside AuthProvider");
  return value;
}
