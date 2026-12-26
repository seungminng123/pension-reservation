self.addEventListener("push", (event) => {
  const { type, id } = event.data?.json() ?? {};
  if (
    !["PENDING", "CANCEL_REQUESTED"].includes(type) ||
    !Number.isSafeInteger(id)
  )
    return;
  const title =
    type === "PENDING" ? "새 예약이 들어왔어요" : "취소 요청이 들어왔어요";
  event.waitUntil(
    self.registration.showNotification(title, {
      body: "펜션 관리자에서 확인해 주세요.",
      icon: "/admin-pwa-192x192.png",
      tag: "pension-" + type + "-" + id,
      data: { type },
    }),
  );
});

self.addEventListener("notificationclick", (event) => {
  event.notification.close();
  const status = event.notification.data?.type;
  if (status !== "PENDING" && status !== "CANCEL_REQUESTED") return;
  event.waitUntil(
    self.clients.openWindow("/admin/reservations?status=" + status),
  );
});
