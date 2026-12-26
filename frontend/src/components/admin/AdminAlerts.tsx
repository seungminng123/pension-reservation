import { useState } from "react";
import { Link } from "react-router-dom";
import { Bell, ChevronRight } from "lucide-react";
import { useMutation, useQuery } from "@tanstack/react-query";
import api from "@/api/axios";
import {
  currentSubscription,
  enablePush,
  disablePush,
  supportsPush,
} from "@/api/adminPush";
import { reservationRefresh } from "./useReservationDate";
import Modal from "@/components/common/Modal";

type Alert = { reservationId: number; status: "PENDING" | "CANCEL_REQUESTED" };
const keyOf = (item: Alert) => item.status + "-" + item.reservationId;

function PushSettings() {
  const subscription = useQuery({
    queryKey: ["adminPushSubscription"],
    queryFn: async () => Boolean(await currentSubscription()),
    retry: false,
    refetchOnWindowFocus: true,
  });
  const toggle = useMutation({
    mutationFn: () => (subscription.data ? disablePush() : enablePush()),
    onSuccess: async () => {
      await subscription.refetch();
    },
  });
  if (!supportsPush())
    return (
      <p>
        이 기기에서는 화면 알림만 지원해요. iPhone에서는 홈 화면에 추가한 앱을
        열어 주세요.
      </p>
    );
  return (
    <section className="space-y-3 border-t border-slate-200 pt-5">
      <h3 className="font-bold">이 기기의 휴대폰 알림</h3>
      <p>예약자 정보는 표시하지 않아요. 로그아웃하면 알림도 꺼져요.</p>
      <button
        className="w-full min-h-14 rounded-xl bg-teal-800 text-white font-bold disabled:opacity-50"
        disabled={
          subscription.isPending || toggle.isPending || subscription.isError
        }
        onClick={() => toggle.mutate()}
      >
        {toggle.isPending || subscription.isPending
          ? "확인 중…"
          : subscription.data
            ? "휴대폰 알림 끄기"
            : "휴대폰 알림 켜기"}
      </button>
      {subscription.isError && (
        <p role="alert">기기 알림 상태를 확인할 수 없어요.</p>
      )}
      {toggle.isError && (
        <p role="alert">
          {toggle.error.constructor === Error
            ? toggle.error.message
            : "알림 설정을 변경하지 못했어요. 연결과 권한을 확인해 주세요."}
        </p>
      )}
    </section>
  );
}

export default function AdminAlerts() {
  const [open, setOpen] = useState(false);
  const [seen, setSeen] = useState(
    () => new Set((sessionStorage.getItem("adminSeenAlerts") ?? "").split(",")),
  );
  const query = useQuery({
    queryKey: ["adminReservations", "alerts"],
    ...reservationRefresh,
    queryFn: async () => (await api.get<Alert[]>("/api/v1/admin/alerts")).data,
  });
  const alerts = query.data ?? [];
  const unread = alerts.filter((item) => !seen.has(keyOf(item)));
  const label = query.isError
    ? "알림 연결 확인"
    : query.isPending
      ? "알림 확인 중"
      : unread.length
        ? "미확인 알림 " + unread.length + "건"
        : "예약 알림";
  return (
    <>
      <button
        onClick={() => setOpen(true)}
        className="flex min-h-14 items-center justify-center gap-2 rounded-xl border border-slate-300 px-3 font-bold text-slate-800"
      >
        <Bell size={21} aria-hidden />
        <span
          aria-live="polite"
          className={unread.length ? "text-rose-800" : ""}
        >
          {label}
        </span>
      </button>
      {open && (
        <Modal title="예약 알림" onClose={() => setOpen(false)}>
          <div className="space-y-4">
            {query.isError ? (
              <button
                className="min-h-14 underline"
                onClick={() => void query.refetch()}
              >
                알림을 불러오지 못했어요. 다시 시도
              </button>
            ) : query.isPending ? (
              <p>알림 확인 중…</p>
            ) : (
              <>
                {(["PENDING", "CANCEL_REQUESTED"] as const).map((status) => (
                  <Link
                    key={status}
                    onClick={() => setOpen(false)}
                    to={"/admin/reservations?status=" + status}
                    className="flex min-h-14 items-center justify-between gap-2 rounded-xl bg-slate-100 p-4 font-bold"
                  >
                    {status === "PENDING" ? "입금 확인" : "취소 요청"}{" "}
                    {alerts.filter((item) => item.status === status).length}건
                    <span className="ml-auto text-rose-800">
                      미확인{" "}
                      {unread.filter((item) => item.status === status).length}건
                    </span>
                    <ChevronRight aria-hidden />
                  </Link>
                ))}
                <button
                  disabled={!unread.length}
                  className="min-h-14 w-full rounded-xl border font-bold disabled:opacity-50"
                  onClick={() => {
                    const keys = alerts.map(keyOf);
                    sessionStorage.setItem("adminSeenAlerts", keys.join(","));
                    setSeen(new Set(keys));
                  }}
                >
                  모두 읽음으로 표시
                </button>
                <p>
                  읽음 표시는 이 탭에서만 유지되며 예약 상태는 바뀌지 않아요.
                </p>
              </>
            )}
            <PushSettings />
          </div>
        </Modal>
      )}
    </>
  );
}
