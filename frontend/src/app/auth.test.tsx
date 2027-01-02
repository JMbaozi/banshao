import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, renderHook, waitFor } from "@testing-library/react";
import type { ReactNode } from "react";
import { afterEach, describe, expect, it, vi } from "vitest";
import type { MeResponse } from "../lib/api/types";
import { AuthProvider, useAuth } from "./auth";

const me: MeResponse = {
  user: { id: "user-1", nickname: "小半", email: "me@example.com" },
  spaces: []
};

function createClient() {
  return new QueryClient({
    defaultOptions: {
      queries: { retry: false, staleTime: Infinity }
    }
  });
}

function authHook(client: QueryClient) {
  return renderHook(() => useAuth(), {
    wrapper: ({ children }: { children: ReactNode }) => (
      <QueryClientProvider client={client}>
        <AuthProvider>{children}</AuthProvider>
      </QueryClientProvider>
    )
  });
}

afterEach(() => {
  vi.unstubAllGlobals();
  localStorage.clear();
});

describe("AuthProvider", () => {
  it("clears the signed-in user immediately without breaking the next login", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue(
        new Response(JSON.stringify(me), {
          status: 200,
          headers: { "content-type": "application/json" }
        })
      )
    );
    const client = createClient();
    client.setQueryData(["dish", "private"], { secret: true });
    const { result } = authHook(client);

    await waitFor(() => expect(result.current.data?.user.email).toBe(me.user.email));

    act(() => result.current.clearAuth());

    await waitFor(() => expect(result.current.data).toBeNull());
    expect(client.getQueryData(["me"])).toBeNull();
    expect(client.getQueryData(["dish", "private"])).toBeUndefined();

    act(() => client.setQueryData(["me"], me));
    await waitFor(() => expect(result.current.data?.user.email).toBe(me.user.email));
  });

  it("treats any unauthorized response as an immediate sign-out", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue(
        new Response(JSON.stringify(me), {
          status: 200,
          headers: { "content-type": "application/json" }
        })
      )
    );
    const client = createClient();
    const { result } = authHook(client);

    await waitFor(() => expect(result.current.data).not.toBeNull());

    act(() => window.dispatchEvent(new Event("banshao:unauthorized")));

    await waitFor(() => expect(result.current.data).toBeNull());
  });
});
