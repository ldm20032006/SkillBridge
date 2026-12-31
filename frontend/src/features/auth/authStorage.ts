export interface AuthUser {
  userId: string;
  email: string;
  username: string | null;
  displayName: string;
  status: string;
  emailVerified: boolean;
  roles: string[];
}

export interface AuthSession {
  tokenType: string;
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  user: AuthUser;
}

const STORAGE_KEY = "skillbridge.auth.session";

export function saveAuthSession(session: AuthSession): void {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
}

export function loadAuthSession(): AuthSession | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? (JSON.parse(raw) as AuthSession) : null;
  } catch {
    return null;
  }
}

export function clearAuthSession(): void {
  localStorage.removeItem(STORAGE_KEY);
}
