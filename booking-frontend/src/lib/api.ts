const API = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

export class ApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

export async function api<T>(path: string, init?: RequestInit): Promise<T> {
  const token = localStorage.getItem("ticket-token");
  let response: Response;
  try {
    response = await fetch(`${API}${path}`, {
      ...init,
      headers: {
        ...(init?.body ? { "Content-Type": "application/json" } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...init?.headers,
      },
    });
  } catch {
    throw new ApiError(
      "Could not reach the booking service. Check that the backend is running.",
      0,
    );
  }

  if (!response.ok) {
    const raw = await response.text();
    let message = raw;
    try {
      const body = JSON.parse(raw) as {
        detail?: string;
        message?: string;
        error?: string;
      };
      message = body.detail ?? body.message ?? body.error ?? raw;
    } catch {
      // Spring may return plain text for security errors.
    }
    const friendly =
      response.status === 401
        ? "Your sign-in has expired. Please sign in again."
        : response.status === 403
          ? "Your account does not have permission to do that."
          : message || `Request failed (${response.status})`;
    if (
      response.status === 401 &&
      path !== "/api/auth/login" &&
      path !== "/api/auth/register"
    ) {
      window.dispatchEvent(new Event("ticket-session-expired"));
    }
    throw new ApiError(friendly, response.status);
  }
  if (response.status === 204) return undefined as T;
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}
