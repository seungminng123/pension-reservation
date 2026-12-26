import api from "./axios";

const base = "/api/v1/admin/push";
const options = { timeout: 8000 };
export const supportsPush = () =>
  window.isSecureContext &&
  "serviceWorker" in navigator &&
  "PushManager" in window &&
  "Notification" in window;

export async function currentSubscription() {
  if (!supportsPush()) return null;
  const registration = await navigator.serviceWorker.getRegistration();
  return registration?.pushManager.getSubscription() ?? null;
}

export async function enablePush() {
  // 권한 요청은 사용자가 버튼을 누른 시점에만 실행한다.
  if ((await Notification.requestPermission()) !== "granted") {
    throw new Error("휴대폰 설정에서 이 사이트의 알림을 허용해 주세요.");
  }
  const { data } = await api.get<{ publicKey: string | null }>(
    base + "/key",
    options,
  );
  if (!data.publicKey)
    throw new Error("서버 알림 설정이 아직 완료되지 않았어요.");
  const registration = await navigator.serviceWorker.getRegistration();
  if (!registration?.active) throw new Error("새로고침 후 다시 시도해 주세요.");
  const old = await registration.pushManager.getSubscription();
  const subscription =
    old ??
    (await registration.pushManager.subscribe({
      userVisibleOnly: true,
      applicationServerKey: data.publicKey,
    }));
  try {
    const { endpoint, keys } = subscription.toJSON();
    await api.post(base + "/subscriptions", { endpoint, ...keys }, options);
  } catch {
    if (!old) await subscription.unsubscribe();
    throw new Error("알림 등록에 실패했어요. 다시 시도해 주세요.");
  }
}

export async function disablePush() {
  const subscription = await currentSubscription();
  if (!subscription) return;
  const endpoint = subscription.endpoint;
  const removed = await subscription.unsubscribe().catch(() => false);
  try {
    await api.post(base + "/unsubscribe", { endpoint }, options);
  } catch {
    if (!removed) throw new Error("휴대폰 설정에서 알림을 차단해 주세요.");
  }
}
