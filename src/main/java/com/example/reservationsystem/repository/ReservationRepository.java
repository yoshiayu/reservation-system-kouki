package com.example.reservationsystem.repository;

import com.example.reservationsystem.entity.Reservation;
import com.example.reservationsystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    // メソッド名からSpring Data JPAが検索処理を作る
    List<Reservation> findByUserOrderByDateDescTimeSlotDescIdDesc(User user);

    List<Reservation> findAllByOrderByDateAscTimeSlotAscIdAsc();

    List<Reservation> findByStaffAndDateAndStatus(User staff, LocalDate date, String status);

    List<Reservation> findByUserAndDateAndStatus(User user, LocalDate date, String status);

    boolean existsByStaffAndDateAndTimeSlotAndStatus(User staff, LocalDate date, LocalTime timeSlot, String status);

    boolean existsByUserAndDateAndTimeSlotAndStatus(User user, LocalDate date, LocalTime timeSlot, String status);
}
