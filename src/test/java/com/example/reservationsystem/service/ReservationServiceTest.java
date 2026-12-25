package com.example.reservationsystem.service;

import com.example.reservationsystem.entity.Reservation;
import com.example.reservationsystem.entity.User;
import com.example.reservationsystem.repository.ReservationRepository;
import com.example.reservationsystem.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// 講師向け：DB不要で予約ルールを確認する。
class ReservationServiceTest {
    private ReservationRepository reservationRepository;
    private UserRepository userRepository;
    private ReservationService service;
    private User customer;
    private User staff;
    private LocalDate tomorrow;
    private final LocalTime nine = LocalTime.of(9, 0);

    @BeforeEach
    void setup() {
        reservationRepository = mock(ReservationRepository.class);
        userRepository = mock(UserRepository.class);
        service = new ReservationService(reservationRepository, userRepository);
        customer = new User("顧客A", "CUSTOMER");
        customer.setId(1L);
        staff = new User("スタッフA", "STAFF");
        staff.setId(3L);
        tomorrow = LocalDate.now().plusDays(1);
    }

    private Reservation booked(LocalTime time) {
        Reservation reservation = new Reservation();
        reservation.setId(10L);
        reservation.setUser(customer);
        reservation.setStaff(staff);
        reservation.setDate(tomorrow);
        reservation.setTimeSlot(time);
        reservation.setStatus("予約済");
        reservation.setMenu("面談");
        return reservation;
    }

    @Test
    void findsOnlyCorrectUserRole() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(userRepository.findById(3L)).thenReturn(Optional.of(staff));
        when(userRepository.findById(999L)).thenReturn(Optional.empty());
        assertSame(customer, service.getCustomer(1L));
        assertSame(staff, service.getStaff(3L));
        assertNull(service.getCustomer(3L));
        assertNull(service.getStaff(1L));
        assertNull(service.getCustomer(999L));
    }

    @Test
    void showsSixteenFutureSlots() {
        List<LocalTime> slots = service.getAvailableTimeSlots(customer, staff, tomorrow);
        assertEquals(16, slots.size());
        assertEquals(nine, slots.get(0));
        assertEquals(LocalTime.of(16, 30), slots.get(15));
    }

    @Test
    void excludesStaffAndCustomerBookedSlots() {
        when(reservationRepository.findByStaffAndDateAndStatus(staff, tomorrow, "予約済"))
                .thenReturn(List.of(booked(nine)));
        when(reservationRepository.findByUserAndDateAndStatus(customer, tomorrow, "予約済"))
                .thenReturn(List.of(booked(LocalTime.of(10, 30))));
        List<LocalTime> slots = service.getAvailableTimeSlots(customer, staff, tomorrow);
        assertEquals(14, slots.size());
        assertFalse(slots.contains(nine));
        assertFalse(slots.contains(LocalTime.of(10, 30)));
    }

    @Test
    void pastDateHasNoSlots() {
        assertTrue(service.getAvailableTimeSlots(customer, staff, tomorrow.minusDays(2)).isEmpty());
        verifyNoInteractions(reservationRepository);
    }

    @Test
    void createsReservation() {
        assertNull(service.createReservation(customer, staff, tomorrow, nine, " 面談 "));
        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationRepository).save(captor.capture());
        Reservation saved = captor.getValue();
        assertSame(customer, saved.getUser());
        assertSame(staff, saved.getStaff());
        assertEquals(tomorrow, saved.getDate());
        assertEquals(nine, saved.getTimeSlot());
        assertEquals("面談", saved.getMenu());
        assertEquals("予約済", saved.getStatus());
    }

    @Test
    void rejectsStaffDoubleBooking() {
        when(reservationRepository.existsByStaffAndDateAndTimeSlotAndStatus(staff, tomorrow, nine, "予約済"))
                .thenReturn(true);
        assertNotNull(service.createReservation(customer, staff, tomorrow, nine, "面談"));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void rejectsCustomerDoubleBooking() {
        when(reservationRepository.existsByUserAndDateAndTimeSlotAndStatus(customer, tomorrow, nine, "予約済"))
                .thenReturn(true);
        assertNotNull(service.createReservation(customer, staff, tomorrow, nine, "面談"));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void rejectsInvalidDateOrTimeOrMenu() {
        assertNotNull(service.createReservation(customer, staff, tomorrow.minusDays(2), nine, "面談"));
        assertNotNull(service.createReservation(customer, staff, tomorrow, LocalTime.of(17, 0), "面談"));
        assertNotNull(service.createReservation(customer, staff, tomorrow, LocalTime.of(9, 15), "面談"));
        assertNotNull(service.createReservation(customer, staff, tomorrow, LocalTime.of(9, 0, 1), "面談"));
        assertNotNull(service.createReservation(customer, staff, tomorrow, nine, " "));
        assertNotNull(service.createReservation(customer, staff, tomorrow, nine, "x".repeat(101)));
        assertNotNull(service.createReservation(customer, staff, null, nine, "面談"));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void handlesDatabaseConflict() {
        when(reservationRepository.save(any(Reservation.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));
        assertNotNull(service.createReservation(customer, staff, tomorrow, nine, "面談"));
    }

    @Test
    void cancelsWithoutDeletingHistory() {
        Reservation reservation = booked(nine);
        when(reservationRepository.findById(10L)).thenReturn(Optional.of(reservation));
        assertNull(service.cancelReservation(customer, 10L));
        assertEquals("キャンセル済", reservation.getStatus());
        verify(reservationRepository).save(reservation);
        verify(reservationRepository, never()).delete(any());
    }

    @Test
    void rejectsOtherCustomerAndMissingReservation() {
        Reservation reservation = booked(nine);
        when(reservationRepository.findById(10L)).thenReturn(Optional.of(reservation));
        when(reservationRepository.findById(99L)).thenReturn(Optional.empty());
        User another = new User("顧客B", "CUSTOMER");
        another.setId(2L);
        assertNotNull(service.cancelReservation(another, 10L));
        assertNotNull(service.cancelReservation(customer, 99L));
        assertEquals("予約済", reservation.getStatus());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void rejectsAlreadyCancelledOrStartedReservation() {
        Reservation cancelled = booked(nine);
        cancelled.setStatus("キャンセル済");
        when(reservationRepository.findById(10L)).thenReturn(Optional.of(cancelled));
        assertNotNull(service.cancelReservation(customer, 10L));
        Reservation started = booked(nine);
        started.setId(11L);
        started.setDate(tomorrow.minusDays(2));
        when(reservationRepository.findById(11L)).thenReturn(Optional.of(started));
        assertNotNull(service.cancelReservation(customer, 11L));
        assertEquals("予約済", started.getStatus());
        verify(reservationRepository, never()).save(any());
    }
}
