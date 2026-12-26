import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import vm from "node:vm";

test("예약 상태만 표시하고 같은 이벤트는 동일한 태그를 쓴다", async () => {
  const listeners = {},
    shown = [],
    opened = [];
  const self = {
    addEventListener: (name, fn) => (listeners[name] = fn),
    registration: {
      showNotification: async (title, options) =>
        shown.push({ title, options }),
    },
    clients: { openWindow: async (url) => opened.push(url) },
  };
  vm.runInNewContext(readFileSync("public/admin-push.js", "utf8"), { self });
  for (const type of ["PENDING", "PENDING", "CANCEL_REQUESTED", "OTHER"]) {
    await listeners.push({
      data: { json: () => ({ type, id: 42, name: "비공개" }) },
      waitUntil: (p) => p,
    });
  }
  assert.equal(shown.length, 3);
  assert.equal(shown[0].options.tag, shown[1].options.tag);
  assert.notEqual(shown[0].options.tag, shown[2].options.tag);
  assert(!JSON.stringify(shown).includes("비공개"));
  await listeners.notificationclick({
    notification: { ...shown[2].options, close() {} },
    waitUntil: (p) => p,
  });
  assert.deepEqual(opened, ["/admin/reservations?status=CANCEL_REQUESTED"]);
});
