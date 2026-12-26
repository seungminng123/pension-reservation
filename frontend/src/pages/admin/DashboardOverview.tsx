import { reservationRefresh } from "@/components/admin/useReservationDate";
import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { ChevronRight, Phone } from "lucide-react";
import { searchAdminReservations } from "@/api/admin";
import { LoadingRows, QueryError } from "@/components/admin/QueryFeedback";
import ReservationStatusBadge from "@/components/admin/ReservationStatusBadge";
import { addDays } from "@/utils/date";

const tasks = [
  ["PENDING", "입금 확인 필요", "border-amber-300 bg-amber-50 text-amber-950"],
  ["CANCEL_REQUESTED", "취소 요청", "border-rose-300 bg-rose-50 text-rose-950"],
] as const;

function TaskLink({ task }: { task: (typeof tasks)[number] }) {
  const [status, label, color] = task;
  const query = useQuery({
    ...reservationRefresh,
    queryKey: ["adminReservations", "dashboard", status],
    queryFn: () => searchAdminReservations({ status, size: 1 }),
    select: (result) => result.totalElements,
  });

  return (
    <Link
      to={`/admin/reservations?status=${status}`}
      className={`flex flex-wrap items-center justify-between gap-2 rounded-xl border p-4 font-bold ${color}`}
    >
      <span className="text-lg">{label}</span>
      <span className="flex items-center gap-1" aria-live="polite">
        {query.isError ? (
          "목록 확인"
        ) : query.isPending ? (
          "조회 중"
        ) : (
          <>
            <strong className="text-3xl tabular-nums">{query.data}</strong>건
          </>
        )}
        <ChevronRight aria-hidden />
      </span>
    </Link>
  );
}

// 날짜 검색에서 퇴실 당일은 제외되므로 전날 이용객 중 오늘 퇴실하는 손님을 찾는다.
async function getGuests(today: string, direction: "checkIn" | "checkOut") {
  const date = direction === "checkIn" ? today : addDays(today, -1);
  const first = await searchAdminReservations({ date, size: 100 });
  const items = [...first.items];
  for (let page = 1; page < first.totalPages; page++) {
    const next = await searchAdminReservations({ date, size: 100, page });
    items.push(...next.items);
  }
  return items.filter(
    (item) =>
      item.status !== "CANCELED" &&
      item[direction] === today &&
      (direction === "checkIn" || item.roomType === "ROOM"),
  );
}

type Props = { today: string; onSelect: (id: number) => void };

export default function DashboardOverview({ today, onSelect }: Props) {
  const [leaving, setLeaving] = useState(false);

  const arrivals = useQuery({
    ...reservationRefresh,
    queryKey: ["adminReservations", "dashboard", today, "checkIn"],
    queryFn: () => getGuests(today, "checkIn"),
  });
  const departures = useQuery({
    ...reservationRefresh,
    queryKey: ["adminReservations", "dashboard", today, "checkOut"],
    queryFn: () => getGuests(today, "checkOut"),
  });
  const guests = leaving ? departures : arrivals;

  return (
    <>
      <section aria-label="전체 이용일 기준 처리할 예약" className="space-y-3">
        <h3 className="text-lg font-semibold">확인할 예약 · 전체 날짜</h3>
        <div className="grid gap-3 sm:grid-cols-2">
          {tasks.map((task) => (
            <TaskLink key={task[0]} task={task} />
          ))}
        </div>
      </section>
      <section className="space-y-3">
        <h3 className="text-xl font-bold">
          오늘 손님 · {today.slice(5).replace("-", "/")}
        </h3>
        <div className="grid grid-cols-2 gap-3">
          {[arrivals, departures].map((query, index) => (
            <button
              key={index}
              type="button"
              aria-pressed={leaving === (index === 1)}
              onClick={() => setLeaving(index === 1)}
              className="min-h-14 rounded-xl border border-slate-300 bg-white px-2 text-lg font-bold aria-pressed:bg-slate-900 aria-pressed:text-white"
            >
              {index === 0 ? "입실·이용" : "퇴실"}{" "}
              {query.data && !query.isError ? query.data.length + "팀" : ""}
            </button>
          ))}
        </div>
        {guests.isError ? (
          <QueryError onRetry={() => void guests.refetch()} />
        ) : guests.isPending ? (
          <LoadingRows />
        ) : !guests.data.length ? (
          <p className="rounded-xl bg-white p-4 text-slate-600">
            오늘 {leaving ? "퇴실" : "입실·이용"} 예정인 손님이 없습니다.
          </p>
        ) : (
          <ul className="grid gap-3 lg:grid-cols-2">
            {guests.data.map((item) => (
              <li
                key={item.reservationId}
                className="rounded-xl border border-slate-200 bg-white p-4"
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <strong className="text-xl">{item.roomName}</strong>
                  <ReservationStatusBadge status={item.status} />
                </div>
                <p className="my-3 break-words text-lg">
                  {item.guestName} 님 · {item.guestCount}명
                </p>
                <div className="grid grid-cols-2 gap-3">
                  <a
                    href={`tel:${item.phoneNumber}`}
                    aria-label={`${item.guestName} 님 전화하기`}
                    className="flex min-h-14 items-center justify-center gap-1 rounded-lg bg-emerald-800 font-bold text-white"
                  >
                    <Phone size={18} aria-hidden /> 전화하기
                  </a>
                  <button
                    type="button"
                    onClick={() => onSelect(item.reservationId)}
                    className="min-h-14 rounded-lg border border-slate-400 font-semibold"
                  >
                    예약 상세
                  </button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>
    </>
  );
}
