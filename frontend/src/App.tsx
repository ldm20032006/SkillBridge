import { Route, Routes } from "react-router-dom";

const MVP_MODULES = [
  { key: "auth", label: "Landing & Authentication", path: "/auth" },
  { key: "dashboard", label: "Dashboard", path: "/" },
  { key: "profile", label: "Profile & Skills", path: "/profile" },
  { key: "mentors", label: "Mentor Marketplace", path: "/mentors" },
  { key: "matching", label: "Matching", path: "/matching" },
  { key: "exchange", label: "Invitation & Skill Exchange", path: "/exchanges" },
  { key: "booking", label: "Booking", path: "/bookings" },
  { key: "chat", label: "Chat", path: "/chat" },
  { key: "notifications", label: "Notification Center", path: "/notifications" },
  { key: "review", label: "Review", path: "/reviews" },
  { key: "admin", label: "Admin & Dispute", path: "/admin" },
];

function HomePage() {
  return (
    <main className="mx-auto max-w-5xl px-6 py-12">
      <header className="mb-10">
        <span className="inline-block rounded-full bg-indigo-100 px-3 py-1 text-xs font-semibold text-indigo-700">
          MVP 1.0 Skeleton
        </span>
        <h1 className="mt-3 text-3xl font-bold tracking-tight text-slate-900">
          SkillBridge – AI-Powered Skill Exchange Platform
        </h1>
        <p className="mt-2 text-slate-600">
          Learn. Teach. Exchange. Grow. Khung dự án Frontend đã sẵn sàng theo đặc tả SRS-SKILLBRIDGE-001.
        </p>
      </header>

      <section className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {MVP_MODULES.map((mod) => (
          <div
            key={mod.key}
            className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm"
          >
            <h2 className="font-semibold text-slate-800">{mod.label}</h2>
            <p className="mt-1 text-xs text-slate-500">
              Feature folder: <code>src/features/{mod.key}</code>
            </p>
          </div>
        ))}
      </section>
    </main>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<HomePage />} />
      <Route path="*" element={<HomePage />} />
    </Routes>
  );
}
