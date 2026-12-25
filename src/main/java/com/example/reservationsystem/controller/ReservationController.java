package com.example.reservationsystem.controller;

import com.example.reservationsystem.entity.User;
import com.example.reservationsystem.service.ReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Controller
public class ReservationController {
    private final ReservationService reservationService;

    @Autowired
    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("customers", reservationService.getCustomers());
        return "index";
    }

    @GetMapping("/reservation/history")
    public String history(@RequestParam("customerId") Long customerId, Model model,
                          RedirectAttributes redirectAttributes) {
        User customer = reservationService.getCustomer(customerId);
        if (customer == null) {
            redirectAttributes.addFlashAttribute("error", "顧客が見つかりません。");
            return "redirect:/";
        }
        model.addAttribute("customer", customer);
        model.addAttribute("reservations", reservationService.getUserReservations(customer));
        model.addAttribute("now", LocalDateTime.now());
        return "reservation_history";
    }

    // GET: スタッフ・日付を選び、サーバーで空き時間を計算する。
    @GetMapping("/reservation/new")
    public String showForm(@RequestParam("customerId") Long customerId,
                           @RequestParam(value = "staffId", required = false) Long staffId,
                           @RequestParam(value = "date", required = false)
                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                           Model model, RedirectAttributes redirectAttributes) {
        User customer = reservationService.getCustomer(customerId);
        if (customer == null) {
            redirectAttributes.addFlashAttribute("error", "顧客が見つかりません。");
            return "redirect:/";
        }

        LocalDate today = LocalDate.now();
        if (date == null) {
            date = today;
        }
        model.addAttribute("customer", customer);
        model.addAttribute("staffs", reservationService.getStaffs());
        model.addAttribute("selectedStaffId", staffId);
        model.addAttribute("selectedDate", date);
        model.addAttribute("today", today);

        if (staffId != null) {
            User staff = reservationService.getStaff(staffId);
            if (staff == null) {
                model.addAttribute("error", "スタッフが見つかりません。");
            } else if (date.isBefore(today)) {
                model.addAttribute("error", "今日以降の日付を選択してください。");
            } else {
                model.addAttribute("selectedStaff", staff);
                model.addAttribute("slots", reservationService.getAvailableTimeSlots(customer, staff, date));
            }
        }
        return "reservation_form";
    }

    // POST: 予約を登録して、成功時は履歴へ、失敗時は予約フォームへ戻す。
    @PostMapping("/reservation/new")
    public String create(@RequestParam("customerId") Long customerId,
                         @RequestParam("staffId") Long staffId,
                         @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                         @RequestParam("timeSlot") @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime timeSlot,
                         @RequestParam("menu") String menu, RedirectAttributes redirectAttributes) {
        User customer = reservationService.getCustomer(customerId);
        if (customer == null) {
            redirectAttributes.addFlashAttribute("error", "顧客が見つかりません。");
            return "redirect:/";
        }
        User staff = reservationService.getStaff(staffId);
        String error;
        if (staff == null) {
            error = "スタッフが見つかりません。";
        } else {
            error = reservationService.createReservation(customer, staff, date, timeSlot, menu);
        }

        redirectAttributes.addAttribute("customerId", customerId);
        if (error != null) {
            redirectAttributes.addFlashAttribute("error", error);
            redirectAttributes.addFlashAttribute("menu", menu);
            redirectAttributes.addAttribute("staffId", staffId);
            redirectAttributes.addAttribute("date", date.toString());
            return "redirect:/reservation/new";
        }
        redirectAttributes.addFlashAttribute("message", "予約を登録しました。");
        return "redirect:/reservation/history";
    }

    @PostMapping("/reservation/cancel")
    public String cancel(@RequestParam("customerId") Long customerId,
                         @RequestParam("reservationId") Long reservationId,
                         RedirectAttributes redirectAttributes) {
        User customer = reservationService.getCustomer(customerId);
        if (customer == null) {
            redirectAttributes.addFlashAttribute("error", "顧客が見つかりません。");
            return "redirect:/";
        }
        String error = reservationService.cancelReservation(customer, reservationId);
        if (error == null) {
            redirectAttributes.addFlashAttribute("message", "予約をキャンセルしました。");
        } else {
            redirectAttributes.addFlashAttribute("error", error);
        }
        redirectAttributes.addAttribute("customerId", customerId);
        return "redirect:/reservation/history";
    }

    @GetMapping("/reservation/list")
    public String list(Model model) {
        model.addAttribute("reservations", reservationService.getAllReservations());
        return "reservation_list";
    }
}
