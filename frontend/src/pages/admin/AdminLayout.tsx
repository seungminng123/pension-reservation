import {
  BedDouble,
  ClipboardList,
  Settings,
  House,
  ChevronRight,
  CalendarDays,
  LayoutDashboard,
  LogOut,
  Plus,
  WalletCards,
  Tags,
} from "lucide-react";
import { useEffect, useState } from "react";
import AdminAlerts from "@/components/admin/AdminAlerts";
import { disablePush } from "@/api/adminPush";
import "./admin.css";
import {
  Link,
  NavLink,
  Outlet,
  useLocation,
  useNavigate,
} from "react-router-dom";
import { useQueryClient } from "@tanstack/react-query";
import { useAdminAuthStore } from "@/stores/adminAuth";
const links = [
  { to: "/admin", label: "운영 현황", icon: LayoutDashboard, end: true },
  { to: "/admin/reservations", label: "예약 관리", icon: CalendarDays },
  { to: "/admin/rooms", label: "객실 관리", icon: BedDouble, end: true },
  { to: "/admin/pricing", label: "가격 관리", icon: Tags },
  { to: "/admin/settlements", label: "매출 확인", icon: WalletCards },
];

const mobileLinks = [
  { to: "/admin", label: "홈", icon: House },
  {
    to: "/admin/reservations?view=calendar",
    label: "달력",
    icon: CalendarDays,
  },
  { to: "/admin/reservations", label: "예약", icon: ClipboardList },
  { to: "/admin/manage", label: "관리", icon: Settings },
];

export function AdminManagementPage() {
  return (
    <section className="space-y-4">
      <h2 className="text-2xl font-bold">펜션 관리</h2>
      {links.slice(2).map(({ to, label, icon: Icon }) => (
        <Link
          key={to}
          to={to}
          className="flex items-center gap-4 rounded-2xl border border-slate-200 bg-white p-5 font-bold shadow-sm"
        >
          <Icon className="text-teal-800" />
          {label}
          <ChevronRight className="ml-auto" />
        </Link>
      ))}
    </section>
  );
}

function MobileMenu() {
  const { pathname, search } = useLocation();
  const params = new URLSearchParams(search);
  const calendar =
    params.get("view") === "calendar" ||
    (params.has("date") && !params.has("status"));
  const active =
    pathname === "/admin" || pathname === "/admin/"
      ? "홈"
      : pathname.startsWith("/admin/reservations")
        ? calendar
          ? "달력"
          : "예약"
        : "관리";
  return (
    <nav
      aria-label="하단 메뉴"
      className="admin-tabs fixed inset-x-0 bottom-0 z-30 grid grid-cols-4 border-t border-slate-200 bg-white lg:hidden"
    >
      {mobileLinks.map(({ to, label, icon: Icon }) => (
        <Link
          key={to}
          to={to}
          aria-current={active === label ? "page" : undefined}
          className="flex min-h-16 flex-col items-center justify-center gap-1 rounded-xl font-semibold text-slate-600 aria-[current=page]:bg-teal-50 aria-[current=page]:text-teal-900"
        >
          <Icon aria-hidden size={23} />
          {label}
        </Link>
      ))}
    </nav>
  );
}
export default function AdminLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  useEffect(() => {
    window.scrollTo(0, 0);
  }, [location.pathname, location.search]);
  const client = useQueryClient();
  const logout = useAdminAuthStore((state) => state.logout);
  const [loggingOut, setLoggingOut] = useState(false);
  useEffect(() => {
    document.title = "펜션 관리자";
    return () => {
      document.title = "펜션 예약";
    };
  }, []);
  return (
    <div className="admin-shell min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex flex-wrap max-w-[1440px] items-center justify-between gap-3 px-4 py-3 sm:px-6">
          <div>
            <h1 className="text-base font-bold sm:text-lg">펜션 관리자</h1>
            <p className="mt-0.5 hidden text-xs text-slate-500 sm:block">
              예약 · 시설 · 정산 운영
            </p>
          </div>
          <AdminAlerts />
          <div className="flex items-center gap-3">
            <NavLink
              to="/reservation?from=admin"
              className="inline-flex min-h-10 items-center gap-1.5 rounded-lg bg-slate-900 px-3 text-sm font-semibold text-white"
            >
              <Plus size={17} />
              예약하기
            </NavLink>
            <button
              type="button"
              aria-label="로그아웃"
              disabled={loggingOut}
              onClick={async () => {
                setLoggingOut(true);
                try {
                  await disablePush();
                } catch {
                  window.alert(
                    "알림 해제를 확인하지 못했어요. 기기 설정에서 사이트 알림을 꺼 주세요.",
                  );
                }
                sessionStorage.removeItem("adminSeenAlerts");
                logout();
                client.clear();
                navigate("/admin/login", { replace: true });
              }}
              className="inline-flex min-h-10 items-center gap-2 rounded-lg border border-slate-200 px-3 text-sm text-slate-600"
            >
              <LogOut size={17} />
              <span className="hidden sm:inline">로그아웃</span>
            </button>
          </div>
        </div>
      </header>
      <div className="mx-auto flex max-w-[1440px] flex-col lg:flex-row">
        <aside className="hidden lg:block shrink-0 border-b border-slate-200 bg-white lg:min-h-[calc(100dvh-70px)] lg:w-56 lg:border-r lg:border-b-0">
          <nav
            aria-label="관리자 메뉴"
            className="grid grid-cols-5 gap-1 p-2 sm:flex sm:flex-wrap lg:sticky lg:top-0 lg:flex-col lg:p-3"
          >
            {links.map(({ to, label, icon: Icon, end }) => (
              <NavLink
                key={to}
                to={to}
                end={end}
                className={({ isActive }) =>
                  `flex min-h-11 min-w-0 flex-col items-center justify-center gap-1 whitespace-nowrap rounded-md px-1 py-1 text-[11px] sm:flex-row sm:justify-start sm:gap-2 sm:px-3 sm:text-sm ${isActive || (to === "/admin/pricing" && /^\/admin\/rooms\/[^/]+\/pricing$/.test(location.pathname)) ? "bg-slate-900 font-semibold text-white" : "text-slate-600 hover:bg-slate-100"}`
                }
              >
                <Icon size={17} />
                {label}
              </NavLink>
            ))}
          </nav>
        </aside>
        <main className="min-w-0 flex-1 p-4 sm:p-6 lg:p-7">
          <Outlet />
        </main>
      </div>
      <MobileMenu />
    </div>
  );
}
