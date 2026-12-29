import { useEffect } from "react";
import { Route, Routes, useNavigate } from "react-router-dom";
import { AdminPage } from "./features/admin/AdminPage";
import { AuthPage } from "./features/auth/AuthPage";
import { BookingPage } from "./features/booking/BookingPage";
import { ChatPage } from "./features/chat/ChatPage";
import { DashboardPage } from "./features/dashboard/DashboardPage";
import { ExchangesPage } from "./features/exchange/ExchangesPage";
import { InvitationsPage } from "./features/exchange/InvitationsPage";
import { LandingPage } from "./features/landing/LandingPage";
import { MatchingPage } from "./features/matching/MatchingPage";
import { MentorsPage } from "./features/mentors/MentorsPage";
import { NotificationsPage } from "./features/notifications/NotificationsPage";
import { ProfilePage } from "./features/profile/ProfilePage";
import { ReviewsPage } from "./features/review/ReviewsPage";

const HASH_ROUTE_MAP: Record<string, string> = {
  "#home": "/",
  "#landing": "/",
  "#auth": "/auth",
  "#login": "/auth",
  "#register": "/auth",
  "#dashboard": "/dashboard",
  "#profile": "/profile",
  "#skills": "/profile",
  "#mentors": "/mentors",
  "#marketplace": "/mentors",
  "#matching": "/matching",
  "#invitations": "/invitations",
  "#exchanges": "/exchanges",
  "#bookings": "/bookings",
  "#chat": "/chat",
  "#notifications": "/notifications",
  "#reviews": "/reviews",
  "#admin": "/admin",
};

function AppRoutes() {
  const navigate = useNavigate();

  useEffect(() => {
    const handleLinkClick = (event: MouseEvent) => {
      const target = (event.target as HTMLElement | null)?.closest("a");
      if (!target) return;
      const href = target.getAttribute("href");
      if (!href) return;

      const mapped = HASH_ROUTE_MAP[href.toLowerCase()];
      if (mapped) {
        event.preventDefault();
        navigate(mapped);
        window.scrollTo({ top: 0, behavior: "smooth" });
      }
    };

    document.addEventListener("click", handleLinkClick);
    return () => document.removeEventListener("click", handleLinkClick);
  }, [navigate]);

  return (
    <Routes>
      <Route path="/" element={<LandingPage />} />
      <Route path="/auth" element={<AuthPage />} />
      <Route path="/dashboard" element={<DashboardPage />} />
      <Route path="/profile" element={<ProfilePage />} />
      <Route path="/mentors" element={<MentorsPage />} />
      <Route path="/matching" element={<MatchingPage />} />
      <Route path="/invitations" element={<InvitationsPage />} />
      <Route path="/exchanges" element={<ExchangesPage />} />
      <Route path="/bookings" element={<BookingPage />} />
      <Route path="/chat" element={<ChatPage />} />
      <Route path="/notifications" element={<NotificationsPage />} />
      <Route path="/reviews" element={<ReviewsPage />} />
      <Route path="/admin" element={<AdminPage />} />
      <Route path="*" element={<LandingPage />} />
    </Routes>
  );
}

export default function App() {
  return <AppRoutes />;
}
