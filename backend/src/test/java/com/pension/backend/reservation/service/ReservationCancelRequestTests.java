package com.pension.backend.reservation.service;

import com.pension.backend.reservation.entity.PaymentMethod;
import com.pension.backend.reservation.entity.Reservation;
import com.pension.backend.reservation.entity.ReservationStatus;
import com.pension.backend.reservation.repository.ReservationRepository;
import com.pension.backend.room.entity.Room;
import com.pension.backend.settlement.service.SettlementService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReservationCancelRequestTests {

    private final LocalDate today =
            LocalDate.now(ZoneId.of("Asia/Seoul"));

    @Mock
    private ReservationRepository repository;

    @InjectMocks
    private ReservationService service;

    @Test
    void 확정된_예약의_취소_요청을_거절하면_확정으로_되돌린다() {
        Reservation reservation = reservation(today.plusDays(2));
        reservation.confirm(PaymentMethod.CARD);
        requestCancel(reservation);
        assertEquals(ReservationStatus.CANCEL_REQUESTED, reservation.getStatus());

        service.rejectCancelRequest(1L);

        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
        assertEquals(PaymentMethod.CARD, reservation.getPaymentMethod());
    }

    @Test
    void 입금_전_예약의_취소_요청을_거절하면_입금_대기로_되돌린다() {
        Reservation reservation = reservation(today.plusDays(2));
        requestCancel(reservation);

        service.rejectCancelRequest(1L);

        assertEquals(ReservationStatus.PENDING, reservation.getStatus());
    }

    @Test
    void 취소_요청_상태가_아니면_거절할_수_없다() {
        Reservation reservation = reservation(today.plusDays(2));
        assertThrows(IllegalStateException.class, () -> service.rejectCancelRequest(1L));

        reservation.cancel();
        assertThrows(IllegalStateException.class, () -> service.rejectCancelRequest(1L));
        assertEquals(ReservationStatus.CANCELED, reservation.getStatus());
    }

    @Test
    void 이용_시작일부터는_취소를_요청할_수_없다() {
        Reservation startsToday = reservation(today);
        assertThrows(IllegalStateException.class, () -> requestCancel(startsToday));
        assertEquals(ReservationStatus.PENDING, startsToday.getStatus());

        Reservation startsTomorrow = reservation(today.plusDays(1));
        requestCancel(startsTomorrow);
        assertEquals(ReservationStatus.CANCEL_REQUESTED, startsTomorrow.getStatus());
    }

    @Test
    void 취소_요청_중인_확정_예약은_정산에_포함한다() {
        Reservation reservation = reservation(today.plusDays(2));
        reservation.confirm(PaymentMethod.CASH);
        requestCancel(reservation);
        when(repository.findAllByStatusInAndConfirmedAtGreaterThanEqualAndConfirmedAtLessThanOrderByConfirmedAtAsc(
                List.of(ReservationStatus.CONFIRMED, ReservationStatus.CANCEL_REQUESTED),
                today.atStartOfDay(),
                today.plusDays(1).atStartOfDay()
        )).thenReturn(List.of(reservation));

        var settlement = new SettlementService(repository).getDailySettlement(today);

        assertEquals(80000L, settlement.getTotalSales());
        assertEquals(80000L, settlement.getCashSales());
    }

    private void requestCancel(Reservation reservation) {
        service.requestCancel(
                reservation.getReservationNumber(),
                reservation.getPhoneNumber()
        );
    }

    private Reservation reservation(LocalDate checkIn) {
        Reservation reservation = new Reservation(
                "R1",
                new Room("ROOM", "101호", "", 80000L, 4, 4, 1, true),
                "테스트", "01000000000", "테스트", 2, 1,
                checkIn, checkIn.plusDays(1), 80000L, 20000L
        );
        when(repository.findById(1L)).thenReturn(Optional.of(reservation));
        when(repository.findByReservationNumberAndPhoneNumber("R1", "01000000000"))
                .thenReturn(Optional.of(reservation));
        return reservation;
    }
}
