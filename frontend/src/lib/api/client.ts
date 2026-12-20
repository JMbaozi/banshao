export interface Problem {
  code: string;
  message: string;
  details: Record<string, unknown>;
  request_id: string;
}

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly details: Record<string, unknown>;
  readonly requestId: string;

  constructor(status: number, problem: Problem) {
    super(problem.message);
    this.name = "ApiError";
    this.status = status;
    this.code = problem.code;
    this.details = problem.details;
    this.requestId = problem.request_id;
  }
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  if (init.body && !(init.body instanceof FormData)) {
    headers.set("Content-Type", "application/json");
  }
  let response: Response;
  try {
    response = await fetch(`/api/v1${path}`, {
      ...init,
      headers,
      credentials: "include"
    });
  } catch {
    throw new ApiError(0, {
      code: "NETWORK_ERROR",
      message: "网络好像断开了，内容已留在本机，稍后再试。",
      details: {},
      request_id: ""
    });
  }
  if (response.status === 204) return undefined as T;
  const contentType = response.headers.get("content-type") ?? "";
  if (!response.ok) {
    let problem: Problem;
    try {
      problem = (await response.json()) as Problem;
    } catch {
      problem = {
        code: "INTERNAL_ERROR",
        message: "服务暂时没有回应，请稍后再试。",
        details: {},
        request_id: response.headers.get("X-Request-ID") ?? ""
      };
    }
    if (
      response.status === 401 &&
      !path.startsWith("/auth/login") &&
      !path.startsWith("/auth/register") &&
      path !== "/auth/me"
    ) {
      window.dispatchEvent(new Event("banshao:unauthorized"));
    }
    throw new ApiError(response.status, problem);
  }
  if (contentType.includes("application/json")) return (await response.json()) as T;
  return (await response.blob()) as T;
}

export function jsonBody(value: unknown): string {
  return JSON.stringify(value);
}
