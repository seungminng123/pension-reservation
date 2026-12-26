import { reservationRefresh } from "@/components/admin/useReservationDate";
import { useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { searchAdminReservations } from "@/api/admin";
import AdminReservationCalendar from "@/components/admin/AdminReservationCalendar";
import ReservationDetailDrawer from "@/components/admin/ReservationDetailDrawer";
import ReservationStatusBadge from "@/components/admin/ReservationStatusBadge";
import { LoadingRows, QueryError } from "@/components/admin/QueryFeedback";
import { scheduleLabel, statusLabels } from "@/utils/adminReservation";
import { isValidDate } from "@/utils/date";
import type { ReservationStatus } from "@/types/reservation";

const statuses = [
  "PENDING",
  "CANCEL_REQUESTED",
  "CONFIRMED",
  "CANCELED",
] as const;

function ReservationList({
  status,
  date,
  onSelect,
}: {
  status?: ReservationStatus;
  date?: string;
  onSelect: (id: number) => void;
}) {
  const [, setFilters] = useSearchParams();
  const [page, setPage] = useState(0);
  const [q, setQuery] = useState("");
  const params = { status, date, page, q };
  const { data, isError, refetch } = useQuery({
    ...reservationRefresh,
    queryKey: ["adminReservations", "search", params],
    queryFn: () => searchAdminReservations(params),
  });
  return (
    <section className="space-y-4">
      <form
        className="flex gap-3"
        onSubmit={(event) => {
          event.preventDefault();
          setPage(0);
          setQuery(
            String(new FormData(event.currentTarget).get("q") ?? "").trim(),
          );
        }}
      >
        <input
          name="q"
          type="search"
          aria-label="예약자 이름 또는 전화번호"
          placeholder="이름 또는 전화번호"
          className="min-h-14 min-w-0 flex-1 rounded-xl border border-slate-400 bg-white px-3 text-lg"
        />
        <button className="min-h-14 rounded-xl bg-slate-900 px-5 text-lg font-bold text-white">
          검색
        </button>
      </form>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <select
          aria-label="예약 상태"
          value={status ?? ""}
          className="min-h-14 rounded-xl border border-slate-400 bg-white px-3 text-lg"
          onChange={(event) => {
            const url = new URLSearchParams();
            if (date) url.set("date", date);
            if (event.target.value) url.set("status", event.target.value);
            else url.set("status", "ALL");
            setPage(0);
            setFilters(url);
          }}
        >
          <option value="">모든 예약 상태</option>
          {statuses.map((value) => (
            <option key={value} value={value}>
              {statusLabels[value]}
            </option>
          ))}
        </select>
        {date && (
          <Link to="/admin/reservations" className="underline">
            {date} 필터 해제
          </Link>
        )}
        <span role="status">
          {data && !isError && `총 ${data.totalElements}건`}
        </span>
      </div>
      {isError ? (
        <QueryError onRetry={() => void refetch()} />
      ) : !data ? (
        <LoadingRows />
      ) : (
        <>
          {!data.items.length && (
            <p className="py-6 text-center">조건에 맞는 예약이 없습니다.</p>
          )}
          {data.items.map((item) => (
            <button
              key={item.reservationId}
              onClick={() => onSelect(item.reservationId)}
              className="block w-full rounded-xl border border-slate-300 bg-white p-4 text-left text-lg"
            >
              <span className="flex flex-wrap items-center justify-between gap-2">
                <strong>
                  {item.guestName} 님 · {item.roomName}
                </strong>
                <ReservationStatusBadge status={item.status} />
              </span>
              <span className="mt-2 block">
                {scheduleLabel(item.roomType, item.checkIn, item.checkOut)}
              </span>
              <span className="mt-1 block">
                입금자 {item.depositorName} · 예약금{" "}
                {item.depositAmount.toLocaleString()}원
              </span>
            </button>
          ))}
          {(page > 0 || !data.last) && (
            <div className="flex items-center justify-between gap-3">
              <button
                disabled={page === 0}
                onClick={() => setPage(page - 1)}
                className="min-h-14 rounded-xl border px-4 disabled:opacity-40"
              >
                이전
              </button>
              <span>{page + 1}쪽</span>
              <button
                disabled={data.last}
                onClick={() => setPage(page + 1)}
                className="min-h-14 rounded-xl border px-4 disabled:opacity-40"
              >
                다음
              </button>
            </div>
          )}
        </>
      )}
    </section>
  );
}

export default function AdminReservationsPage() {
  const [params] = useSearchParams();
  const input = params.get("date") ?? "";
  const date = isValidDate(input) ? input : undefined;
  const status = statuses.find((value) => value === params.get("status"));
  const calendar =
    params.get("view") === "calendar" || (date && !params.has("status"));
  const [selected, setSelected] = useState<number | null>(null);
  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-2xl font-bold tracking-tight">
          {calendar ? "예약 달력" : "예약 손님 찾기"}
        </h2>
        <Link
          className="hidden min-h-14 items-center rounded-xl border border-slate-300 bg-white px-5 font-bold lg:flex"
          to={
            calendar
              ? "/admin/reservations"
              : "/admin/reservations?view=calendar"
          }
        >
          {calendar ? "예약 손님 찾기" : "달력 보기"}
        </Link>
      </div>
      {calendar ? (
        <AdminReservationCalendar
          key={date}
          initialDate={date}
          onSelect={setSelected}
        />
      ) : (
        <ReservationList
          key={params.toString()}
          status={status}
          date={date}
          onSelect={setSelected}
        />
      )}
      {selected !== null && (
        <ReservationDetailDrawer
          key={selected}
          reservationId={selected}
          onClose={() => setSelected(null)}
        />
      )}
    </div>
  );
}
