import { apiRequest } from "@/shared/api/client";
import {
  clearAuthSession,
  loadAuthSession,
  saveAuthSession,
  type AuthSession,
  type AuthUser,
} from "./authStorage";

export interface RegisterPayload {
  email: string;
  username?: string;
  password: string;
  displayName?: string;
}

export interface LoginPayload {
  identifier: string;
  password: string;
}

function requireData<T>(data: T | null): T {
  if (data === null) {
    throw new Error("Phản hồi từ máy chủ không hợp lệ.");
  }
  return data;
}

export const authApi = {
  async register(payload: RegisterPayload): Promise<AuthSession> {
    const res = await apiRequest<AuthSession>("/auth/register", {
      method: "POST",
      body: JSON.stringify(payload),
    });
    const session = requireData(res.data);
    saveAuthSession(session);
    return session;
  },

  async login(payload: LoginPayload): Promise<AuthSession> {
    const res = await apiRequest<AuthSession>("/auth/login", {
      method: "POST",
      body: JSON.stringify(payload),
    });
    const session = requireData(res.data);
    saveAuthSession(session);
    return session;
  },

  async refresh(): Promise<AuthSession | null> {
    const current = loadAuthSession();
    if (!current?.refreshToken) return null;
    try {
      const res = await apiRequest<AuthSession>("/auth/refresh", {
        method: "POST",
        body: JSON.stringify({ refreshToken: current.refreshToken }),
      });
      const session = requireData(res.data);
      saveAuthSession(session);
      return session;
    } catch {
      clearAuthSession();
      return null;
    }
  },

  async logout(): Promise<void> {
    const current = loadAuthSession();
    try {
      await apiRequest<{ message: string }>("/auth/logout", {
        method: "POST",
        body: JSON.stringify({ refreshToken: current?.refreshToken }),
      });
    } finally {
      clearAuthSession();
    }
  },

  async me(): Promise<AuthUser> {
    const res = await apiRequest<AuthUser>("/auth/me", { method: "GET" });
    return requireData(res.data);
  },
};
