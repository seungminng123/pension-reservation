import { useState, useSyncExternalStore } from "react";

export const reservationRefresh = {
  refetchInterval: 30_000,
  refetchOnWindowFocus: "always",
} as const;

const formatter = new Intl.DateTimeFormat("sv-SE", { timeZone: "Asia/Seoul" });
const getToday = () => formatter.format(new Date());

function subscribeToDate(notify: () => void) {
  let timer: number;
  function update() {
    window.clearTimeout(timer);
    const midnight = Date.parse(getToday() + "T00:00:00+09:00");
    timer = window.setTimeout(
      update,
      Math.max(1, midnight + 86_400_000 - Date.now()),
    );
    notify();
  }
  update();
  document.addEventListener("visibilitychange", update);
  window.addEventListener("focus", update);
  return () => {
    window.clearTimeout(timer);
    document.removeEventListener("visibilitychange", update);
    window.removeEventListener("focus", update);
  };
}

export function useReservationDate(initialDate?: string) {
  const today = useSyncExternalStore(subscribeToDate, getToday);
  // 오늘을 보고 있을 때만 자정에 선택일도 함께 바뀐다.
  const [selected, setSelected] = useState(
    initialDate === today ? undefined : initialDate,
  );
  const setDate = (next: string) =>
    setSelected(next === today ? undefined : next);
  return { today, date: selected ?? today, setDate };
}
