import { loadAuthSession, type AuthSession } from "./authStorage";

export interface CurrentUserInfo {
  session: AuthSession | null;
  displayName: string;
  subtitle: string;
  initials: string;
}

export function getInitials(name: string): string {
  const parts = name
    .trim()
    .split(/\s+/)
    .filter(Boolean);
  if (parts.length === 0) return "SB";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

export function useCurrentUser(): CurrentUserInfo {
  const session = loadAuthSession();
  const displayName = session?.user.displayName ?? "Khách";
  const subtitle = session?.user.username
    ? `@${session.user.username}`
    : session?.user.email ?? "Chưa đăng nhập";

  return {
    session,
    displayName,
    subtitle,
    initials: getInitials(displayName),
  };
}
