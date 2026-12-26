package com.pension.backend.notification;

public record ReservationPushEvent(String type, Long id) {
    public ReservationPushEvent {
        if (!("PENDING".equals(type) || "CANCEL_REQUESTED".equals(type)) || id == null || id <= 0) {
            throw new IllegalArgumentException("잘못된 예약 알림입니다.");
        }
    }
}
