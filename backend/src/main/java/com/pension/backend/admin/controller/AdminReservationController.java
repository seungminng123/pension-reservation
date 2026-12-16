package com.pension.backend.admin.controller;

import com.pension.backend.reservation.dto.AdminReservationCalendarDayResponse;
import com.pension.backend.reservation.dto.AdminReservationCalendarItemResponse;
import com.pension.backend.reservation.dto.AdminReservationDetailResponse;
import com.pension.backend.reservation.dto.AdminReservationListResponse;
import com.pension.backend.reservation.dto.AdminReservationMemoRequest;
import com.pension.backend.reservation.dto.AdminReservationPageResponse;
import com.pension.backend.reservation.dto.ReservationConfirmRequest;
import com.pension.backend.reservation.dto.ReservationStatusResponse;
import com.pension.backend.reservation.entity.ReservationStatus;
import com.pension.backend.reservation.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping(
        "/api/v1/admin/reservations"
)
@Tag(
        name = "관리자 예약",
        description = "관리자 예약 및 예약 캘린더 API"
)
@SecurityRequirement(
        name = "bearerAuth"
)
public class AdminReservationController {

    private final ReservationService
            reservationService;

    // 예약 목록 조회
    @Operation(
            summary = "예약 목록 조회"
    )
    @GetMapping
    public List<AdminReservationListResponse>
    getReservations(
            @Parameter(
                    description = "예약 상태 필터. 생략 시 전체 조회"
            )
            @RequestParam(required = false)
            ReservationStatus status
    ) {
        return reservationService
                .getAdminReservations(
                        status
                );
    }

    // 예약 검색 및 페이지 조회
    @Operation(
            summary = "예약 검색 및 페이지 조회",
            description = """
                관리자 예약 목록을 검색합니다.

                예약자명, 전화번호, 예약번호 검색과
                예약 상태, 이용 날짜 필터를 지원합니다.

                이용 날짜는 체크아웃 당일을 제외합니다.
                결과는 최신 예약순으로 반환됩니다.
                """
    )
    @GetMapping(
            "/search"
    )
    public AdminReservationPageResponse
    searchReservations(

            @Parameter(
                    description = "예약자명, 전화번호, 예약번호 검색어",
                    example = "김승민"
            )
            @RequestParam(required = false)
            String q,

            @Parameter(
                    description = "예약 상태. 생략 시 전체 상태 조회",
                    example = "PENDING"
            )
            @RequestParam(required = false)
            ReservationStatus status,

            @Parameter(
                    description = "이용 날짜",
                    example = "2026-09-23"
            )
            @RequestParam(required = false)
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate date,

            @Parameter(
                    description = "페이지 번호. 0부터 시작",
                    example = "0"
            )
            @RequestParam(
                    defaultValue = "0"
            )
            int page,

            @Parameter(
                    description = "페이지당 예약 수. 최대 100",
                    example = "20"
            )
            @RequestParam(
                    defaultValue = "20"
            )
            int size
    ) {
        return reservationService
                .searchAdminReservations(
                        q,
                        status,
                        date,
                        page,
                        size
                );
    }

    // 월별 예약 캘린더 조회
    @Operation(
            summary = "월별 예약 상태 및 시설 유형별 집계 조회",
            description = "기존 월간 합계와 roomPendingCount, roomConfirmedCount, pyeongsangPendingCount, pyeongsangConfirmedCount를 반환합니다. checkIn <= date < checkOut 기준이며 시설별 건수는 PENDING·CONFIRMED만 집계합니다. 월의 모든 날짜를 반환하고 예약이 없는 날짜나 시설 타입은 0입니다."
    )
    @GetMapping("/calendar")
    public List<AdminReservationCalendarDayResponse>
    getReservationCalendar(
            @Parameter(
                    example = "2026"
            )
            @RequestParam
            int year,

            @Parameter(
                    example = "9"
            )
            @RequestParam
            int month
    ) {
        return reservationService
                .getAdminReservationCalendar(
                        year,
                        month
                );
    }

    // 특정 날짜 예약 조회
    @Operation(
            summary = "특정 날짜 예약 조회",
            description = "해당 날짜에 이용 중인 예약을 조회합니다."
    )
    @GetMapping(
            "/calendar/{date}"
    )
    public List<AdminReservationCalendarItemResponse>
    getReservationsByDate(
            @PathVariable
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate date
    ) {
        return reservationService
                .getAdminReservationsByDate(
                        date
                );
    }

    // 예약 상세 조회
    @Operation(
            summary = "예약 상세 조회"
    )
    @GetMapping(
            "/{reservationId}"
    )
    public AdminReservationDetailResponse
    getReservation(
            @PathVariable
            Long reservationId
    ) {
        return reservationService
                .getAdminReservation(
                        reservationId
                );
    }

    // 관리자 메모 수정
    @Operation(
            summary = "관리자 예약 메모 수정",
            description = "관리자만 확인할 수 있는 예약 메모를 저장하거나 수정합니다."
    )
    @PatchMapping(
            "/{reservationId}/memo"
    )
    public AdminReservationDetailResponse
    updateReservationMemo(
            @PathVariable
            Long reservationId,

            @Valid
            @RequestBody
            AdminReservationMemoRequest request
    ) {
        return reservationService
                .updateAdminMemo(
                        reservationId,
                        request.getMemo()
                );
    }

    // 예약 확정
    @Operation(
            summary = "예약 확정",
            description = "카드 또는 현금 결제 수단을 선택한 뒤 예약을 확정합니다."
    )
    @PatchMapping(
            "/{reservationId}/confirm"
    )
    public ReservationStatusResponse
    confirmReservation(
            @PathVariable
            Long reservationId,

            @Valid
            @RequestBody
            ReservationConfirmRequest request
    ) {
        return reservationService
                .confirmReservation(
                        reservationId,
                        request.getPaymentMethod()
                );
    }

    // 예약 취소
    @Operation(
            summary = "예약 취소"
    )
    @PatchMapping(
            "/{reservationId}/cancel"
    )
    public ReservationStatusResponse
    cancelReservation(
            @PathVariable
            Long reservationId
    ) {
        return reservationService
                .cancelReservation(
                        reservationId
                );
    }

    // 취소 요청 거절
    @Operation(
            summary = "취소 요청 거절",
            description = "취소 요청을 거절하고 예약을 이전 상태로 되돌립니다. 확정 이력이 있으면 CONFIRMED, 없으면 PENDING으로 복원합니다."
    )
    @PatchMapping(
            "/{reservationId}/cancel-request/reject"
    )
    public ReservationStatusResponse
    rejectCancelRequest(
            @PathVariable
            Long reservationId
    ) {
        return reservationService
                .rejectCancelRequest(
                        reservationId
                );
    }
}
