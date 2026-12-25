package com.example.reservationsystem.service;

import com.example.reservationsystem.entity.Reservation;
import com.example.reservationsystem.entity.User;
import com.example.reservationsystem.repository.ReservationRepository;
import com.example.reservationsystem.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReservationService {
    private static final LocalTime OPEN_TIME = LocalTime.of(9, 0);
    private static final LocalTime CLOSE_TIME = LocalTime.of(17, 0);
    private static final int SLOT_MINUTES = 30;
    private static final String BOOKED = "予約済";
    private static final String CANCELLED = "キャンセル済";

    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;

    @Autowired
    public ReservationService(ReservationRepository reservationRepository, UserRepository userRepository) {
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
    }

    public List<User> getCustomers() {
        return userRepository.findByRoleOrderByIdAsc("CUSTOMER");
    }

    public List<User> getStaffs() {
        return userRepository.findByRoleOrderByIdAsc("STAFF");
    }

    public User getCustomer(Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null || !"CUSTOMER".equals(user.getRole())) {
            return null;
        }
        return user;
    }

    public User getStaff(Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null || !"STAFF".equals(user.getRole())) {
            return null;
        }
        return user;
    }

    public List<Reservation> getUserReservations(User customer) {
        return reservationRepository.findByUserOrderByDateDescTimeSlotDescIdDesc(customer);
    }

    public List<Reservation> getAllReservations() {
        return reservationRepository.findAllByOrderByDateAscTimeSlotAscIdAsc();
    }

    // 09:00から16:30までの30分枠を作り、予約済・過去の枠を除外する。
    public List<LocalTime> getAvailableTimeSlots(User customer, User staff, LocalDate date) {
        List<LocalTime> availableSlots = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        if (date.isBefore(now.toLocalDate())) {
            return availableSlots;
        }
        List<Reservation> staffReservations = reservationRepository.findByStaffAndDateAndStatus(staff, date, BOOKED);
        List<Reservation> customerReservations = reservationRepository.findByUserAndDateAndStatus(customer, date, BOOKED);

        LocalTime time = OPEN_TIME;
        while (time.isBefore(CLOSE_TIME)) {
            boolean available = LocalDateTime.of(date, time).isAfter(now);
            for (Reservation reservation : staffReservations) {
                if (time.equals(reservation.getTimeSlot())) {
                    available = false;
                }
            }
            for (Reservation reservation : customerReservations) {
                if (time.equals(reservation.getTimeSlot())) {
                    available = false;
                }
            }
            if (available) {
                availableSlots.add(time);
            }
            time = time.plusMinutes(SLOT_MINUTES);
        }
        return availableSlots;
    }

    // 正常ならnull、入力・予約ルール違反ならエラーメッセージを返す。
    public String createReservation(User customer, User staff, LocalDate date, LocalTime timeSlot, String menu) {
        if (menu == null || menu.isBlank() || menu.strip().length() > 100) {
            return "メニューを1〜100文字で入力してください。";
        }
        if (date == null || timeSlot == null) {
            return "予約日と時間を選択してください。";
        }
        if (timeSlot.isBefore(OPEN_TIME) || !timeSlot.isBefore(CLOSE_TIME)
                || timeSlot.getMinute() % SLOT_MINUTES != 0
                || timeSlot.getSecond() != 0 || timeSlot.getNano() != 0) {
            return "営業時間内の30分枠を選択してください。";
        }
        if (!LocalDateTime.of(date, timeSlot).isAfter(LocalDateTime.now())) {
            return "過去または開始済みの時間には予約できません。";
        }
        if (reservationRepository.existsByStaffAndDateAndTimeSlotAndStatus(staff, date, timeSlot, BOOKED)) {
            return "このスタッフは同じ時間に予約済みです。";
        }
        if (reservationRepository.existsByUserAndDateAndTimeSlotAndStatus(customer, date, timeSlot, BOOKED)) {
            return "この顧客は同じ時間に予約済みです。";
        }

        Reservation reservation = new Reservation();
        reservation.setUser(customer);
        reservation.setStaff(staff);
        reservation.setDate(date);
        reservation.setTimeSlot(timeSlot);
        reservation.setMenu(menu.strip());
        reservation.setStatus(BOOKED);

        // DB側にも重複を防ぐ制約がある。空き枠を見た後に他の予約が入る場合に備える。
        try {
            reservationRepository.save(reservation);
        } catch (DataIntegrityViolationException e) {
            return "予約を保存できません。空き時間を再確認してください。";
        }
        return null;
    }

    // 物理削除せず、キャンセル状態で履歴を残す。
    public String cancelReservation(User customer, Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId).orElse(null);
        if (reservation == null || !customer.getId().equals(reservation.getUser().getId())) {
            return "選択した顧客の予約が見つかりません。";
        }
        if (!BOOKED.equals(reservation.getStatus())) {
            return "すでにキャンセル済みです。";
        }
        if (!LocalDateTime.of(reservation.getDate(), reservation.getTimeSlot()).isAfter(LocalDateTime.now())) {
            return "開始済みの予約はキャンセルできません。";
        }
        reservation.setStatus(CANCELLED);
        reservationRepository.save(reservation);
        return null;
    }
}
