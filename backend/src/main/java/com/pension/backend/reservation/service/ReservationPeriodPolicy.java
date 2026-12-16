package com.pension.backend.reservation.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

// 예약 가능 기간 및 최대 이용일 기준
@Component
public class ReservationPeriodPolicy {

    // 서버 시간대와 관계없이 한국 날짜를 기준으로 판단
    static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    private static final String PYEONGSANG = "PYEONGSANG";

    private final int maxRoomNights;
    private final int maxPyeongsangDays;
    private final int maxAdvanceDays;

    public ReservationPeriodPolicy(
            @Value("${reservation.max-room-nights}") int maxRoomNights,
            @Value("${reservation.max-pyeongsang-days}") int maxPyeongsangDays,
            @Value("${reservation.max-advance-days}") int maxAdvanceDays
    ) {
        this.maxRoomNights = maxRoomNights;
        this.maxPyeongsangDays = maxPyeongsangDays;
        this.maxAdvanceDays = maxAdvanceDays;
    }

    // 시설 종류와 관계없는 공통 검증
    public void validate(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new IllegalArgumentException(
                    "체크인과 체크아웃 날짜를 입력해 주세요."
            );
        }

        if (!checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException(
                    "체크아웃 날짜는 체크인 날짜보다 이후여야 합니다."
            );
        }

        LocalDate today = LocalDate.now(ZONE);

        if (checkIn.isBefore(today)) {
            throw new IllegalArgumentException(
                    "지난 날짜에는 예약할 수 없습니다."
            );
        }

        if (checkIn.isAfter(today.plusDays(maxAdvanceDays))) {
            throw new IllegalArgumentException(
                    "오늘부터 " + maxAdvanceDays + "일 이내의 날짜만 예약할 수 있습니다."
            );
        }

        validateLength(
                checkIn,
                checkOut,
                Math.max(maxRoomNights, maxPyeongsangDays)
        );
    }

    // 시설 종류별 최대 이용일 검증
    public void validateLength(
            String roomType,
            LocalDate checkIn,
            LocalDate checkOut
    ) {
        validateLength(
                checkIn,
                checkOut,
                PYEONGSANG.equals(roomType)
                        ? maxPyeongsangDays
                        : maxRoomNights
        );
    }

    private void validateLength(
            LocalDate checkIn,
            LocalDate checkOut,
            int maxDays
    ) {
        if (ChronoUnit.DAYS.between(checkIn, checkOut) > maxDays) {
            throw new IllegalArgumentException(
                    "한 번에 최대 " + maxDays + "일까지 예약할 수 있습니다."
            );
        }
    }
}
