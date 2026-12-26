package com.pension.backend.notification;

import com.pension.backend.reservation.entity.Reservation;
import com.pension.backend.reservation.entity.ReservationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.repository.Repository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
class AdminAlertController {
    private final AlertRepository alerts;

    @GetMapping("/api/v1/admin/alerts")
    List<Alert> activeAlerts() {
        return alerts.findByStatusIn(List.of(
                ReservationStatus.PENDING, ReservationStatus.CANCEL_REQUESTED
        ));
    }

    record Alert(Long reservationId, ReservationStatus status) {}
}

// 매번 전화번호나 이름을 조회하지 않고 미처리 예약 식별자와 상태만 반환한다.
interface AlertRepository extends Repository<Reservation, Long> {
    List<AdminAlertController.Alert> findByStatusIn(List<ReservationStatus> statuses);
}
