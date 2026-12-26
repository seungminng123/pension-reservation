package com.pension.backend.reservation.service;

import com.pension.backend.price.service.RoomDailyPriceService;
import com.pension.backend.reservation.dto.ReservationCreateRequest;
import com.pension.backend.reservation.repository.ReservationRepository;
import com.pension.backend.room.entity.Room;
import com.pension.backend.room.repository.RoomImageRepository;
import com.pension.backend.room.repository.RoomRepository;
import com.pension.backend.room.service.RoomService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReservationPeriodPolicyTests {

    private final ReservationPeriodPolicy policy =
            new ReservationPeriodPolicy(7, 1, 90);

    private final LocalDate today =
            LocalDate.now(ReservationPeriodPolicy.ZONE);

    @Test
    void 체크인은_오늘부터_90일_뒤까지_허용한다() {
        assertDoesNotThrow(() -> policy.validate(today, today.plusDays(1)));
        assertDoesNotThrow(() -> policy.validate(today.plusDays(90), today.plusDays(97)));
        assertRejected(() -> policy.validate(today.plusDays(91), today.plusDays(92)));
        assertRejected(() -> policy.validate(today.minusDays(1), today.plusDays(1)));
    }

    @Test
    void 방은_7박까지_평상은_1일까지_허용한다() {
        assertDoesNotThrow(() -> policy.validateLength("ROOM", today, today.plusDays(7)));
        assertRejected(() -> policy.validateLength("ROOM", today, today.plusDays(8)));
        assertDoesNotThrow(() -> policy.validateLength("PYEONGSANG", today, today.plusDays(1)));
        assertRejected(() -> policy.validateLength("PYEONGSANG", today, today.plusDays(2)));
    }

    @Test
    void 기준을_넘는_예약은_저장하지_않는다() {
        ReservationRepository reservations = mock(ReservationRepository.class);
        RoomRepository rooms = mock(RoomRepository.class);
        ReservationService service = new ReservationService(
                reservations, rooms, mock(RoomDailyPriceService.class), policy, event -> {}
        );
        when(rooms.findByIdForUpdate(1L)).thenReturn(Optional.of(room("ROOM")));
        when(rooms.findByIdForUpdate(2L)).thenReturn(Optional.of(room("PYEONGSANG")));

        assertRejected(() -> service.createReservation(request(1L, today.plusYears(10))));
        assertRejected(() -> service.createReservation(request(2L, today.plusDays(2))));
        verify(reservations, never()).save(any());
    }

    @Test
    void 예약_가능_조회에도_같은_기준을_적용한다() {
        RoomRepository rooms = mock(RoomRepository.class);
        RoomService service = new RoomService(
                rooms,
                mock(ReservationRepository.class),
                mock(RoomDailyPriceService.class),
                mock(RoomImageRepository.class),
                policy
        );
        when(rooms.findByRoomIdAndActiveTrue(2L)).thenReturn(Optional.of(room("PYEONGSANG")));

        assertRejected(() -> service.getAvailableRooms(today, today.plusDays(8)));
        assertRejected(() -> service.checkAvailability(2L, today, today.plusDays(2), 1));
    }

    private void assertRejected(org.junit.jupiter.api.function.Executable executable) {
        assertThrows(IllegalArgumentException.class, executable);
    }

    private Room room(String type) {
        return new Room(type, "테스트", "", 10000L, 4, 4, 1, true);
    }

    private ReservationCreateRequest request(Long roomId, LocalDate checkOut) {
        ReservationCreateRequest request = mock(ReservationCreateRequest.class);
        when(request.getRoomId()).thenReturn(roomId);
        when(request.getCheckIn()).thenReturn(today);
        when(request.getCheckOut()).thenReturn(checkOut);
        when(request.getGuestCount()).thenReturn(1);
        when(request.getQuantity()).thenReturn(1);
        return request;
    }
}
