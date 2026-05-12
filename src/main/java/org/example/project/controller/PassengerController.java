package org.example.project.controller;

import jakarta.validation.Valid;
import org.example.project.dto.*;
import org.example.project.entity.Location;
import org.example.project.entity.Trip;
import org.example.project.exception.BusinessException;
import org.example.project.exception.ResourceNotFoundException;
import org.example.project.exception.SeatConflictException;
import org.example.project.repository.LocationRepository;
import org.example.project.repository.TripRepository;
import org.example.project.service.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Controller
public class PassengerController {
    private static final Logger log = LoggerFactory.getLogger(PassengerController.class);

    private final TripService tripService;
    private final SeatService seatService;
    private final TicketService ticketService;
    private final UserService userService;
    private final EmailService emailService;
    private final LocationRepository locationRepository;
    private final TripRepository tripRepository;

    public PassengerController(
            TripService tripService,
            SeatService seatService,
            TicketService ticketService,
            UserService userService,
            EmailService emailService,
            LocationRepository locationRepository,
            TripRepository tripRepository
    ) {
        this.tripService = tripService;
        this.seatService = seatService;
        this.ticketService = ticketService;
        this.userService = userService;
        this.emailService = emailService;
        this.locationRepository = locationRepository;
        this.tripRepository = tripRepository;
    }

    // ─────────────────────────────────────────────────────────────
    // Trip Search
    // ─────────────────────────────────────────────────────────────

    @GetMapping("/trips/search")
    public String searchTripsPage(
            @RequestParam(required = false) Long departureLocationId,
            @RequestParam(required = false) Long arrivalLocationId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Model model
    ) {
        try {
            List<Location> locations = locationRepository.findAll();
            model.addAttribute("locations", locations);
            model.addAttribute("selectedDepartureId", departureLocationId);
            model.addAttribute("selectedArrivalId", arrivalLocationId);
            model.addAttribute("selectedDate", date);

            if (departureLocationId != null && arrivalLocationId != null && date != null) {
                TripSearchRequest request = new TripSearchRequest();
                request.setDepartureLocationId(departureLocationId);
                request.setArrivalLocationId(arrivalLocationId);
                request.setDate(date);
                List<TripResponse> trips = tripService.searchTrips(request);
                model.addAttribute("trips", trips);
                model.addAttribute("searched", true);
            }
            return "search";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Failed to search trips: " + e.getMessage());
            model.addAttribute("locations", locationRepository.findAll());
            return "search";
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Seat Selection (đã sửa: kiểm tra thời gian, sinh ghế nếu thiếu)
    // ─────────────────────────────────────────────────────────────

    @GetMapping("/trips/{tripId}/seats")
    public String seatSelectionPage(@PathVariable Long tripId,
                                    Authentication authentication,
                                    Model model) {
        boolean isAuthenticated = authentication != null && authentication.isAuthenticated()
                && !(authentication.getPrincipal() instanceof String && authentication.getPrincipal().equals("anonymousUser"));
        model.addAttribute("isAuthenticated", isAuthenticated);

        try {
            // 1. Lấy trip
            Trip trip = tripRepository.findById(tripId).orElse(null);
            if (trip == null) {
                model.addAttribute("errorMessage", "Trip không tồn tại. ID: " + tripId);
                model.addAttribute("seatsByRow", new TreeMap<>());
                model.addAttribute("tripId", tripId);
                return "seat-selection";
            }

            // 2. Kiểm tra bus
            if (trip.getBus() == null) {
                model.addAttribute("errorMessage", "Chuyến xe chưa được gán xe. Vui lòng liên hệ admin.");
                model.addAttribute("seatsByRow", new TreeMap<>());
                model.addAttribute("trip", trip);
                model.addAttribute("tripId", tripId);
                return "seat-selection";
            }

            // 3. Kiểm tra thời gian khởi hành
            if (trip.getDepartureTime().isBefore(LocalDateTime.now())) {
                model.addAttribute("errorMessage", "Chuyến xe đã khởi hành, không thể chọn ghế.");
                model.addAttribute("seatsByRow", new TreeMap<>());
                model.addAttribute("trip", trip);
                model.addAttribute("tripId", tripId);
                return "seat-selection";
            }

            // 4. Lấy danh sách ghế
            List<SeatResponse> seats = seatService.getSeatsByTrip(tripId);
            if (seats.isEmpty()) {
                // Tự động sinh ghế nếu chưa có
                seatService.generateSeatsForTrip(tripId, trip.getBus().getTotalSeats());
                seats = seatService.getSeatsByTrip(tripId);
                log.info("Đã sinh {} ghế cho trip {}", seats.size(), tripId);
            }

            if (seats.isEmpty()) {
                model.addAttribute("errorMessage", "Không có ghế nào cho chuyến xe này. Hãy liên hệ admin.");
                model.addAttribute("seatsByRow", new TreeMap<>());
                model.addAttribute("trip", trip);
                model.addAttribute("tripId", tripId);
                return "seat-selection";
            }

            // 5. Sắp xếp ghế theo hàng và cột
            Map<Integer, List<SeatResponse>> seatsByRow = new TreeMap<>();
            for (SeatResponse seat : seats) {
                int row = (seat.getSeatRow() != null) ? seat.getSeatRow() : 0;
                seatsByRow.computeIfAbsent(row, k -> new ArrayList<>()).add(seat);
            }
            for (List<SeatResponse> rowSeats : seatsByRow.values()) {
                rowSeats.sort(Comparator.comparingInt(s -> s.getSeatColumn() != null ? s.getSeatColumn() : 0));
            }

            model.addAttribute("tripId", tripId);
            model.addAttribute("trip", trip);
            model.addAttribute("seatsByRow", seatsByRow);

        } catch (Exception e) {
            log.error("Lỗi khi load trang chọn ghế cho trip {}: {}", tripId, e.getMessage(), e);
            model.addAttribute("errorMessage", "Lỗi hệ thống: " + e.getMessage());
            model.addAttribute("seatsByRow", new TreeMap<>());
            model.addAttribute("tripId", tripId);
        }
        return "seat-selection";
    }

    // ─────────────────────────────────────────────────────────────
    // Book Ticket
    // ─────────────────────────────────────────────────────────────

    @PostMapping("/tickets/book")
    @PreAuthorize("hasAnyRole('PASSENGER', 'STAFF', 'ADMIN')")
    public String bookTicket(
            @Valid @ModelAttribute TicketBookingRequest request,
            BindingResult bindingResult,
            Authentication auth,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid booking data.");
            return "redirect:/trips/" + request.getTripId() + "/seats";
        }
        try {
            TicketResponse ticket = ticketService.bookTicket(request, auth.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Booking successful! Ticket code: " + ticket.getTicketCode());
            return "redirect:/my-tickets";
        } catch (SeatConflictException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Seat already booked.");
            return "redirect:/trips/" + request.getTripId() + "/seats";
        } catch (ResourceNotFoundException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Trip or seat not found.");
            return "redirect:/trips/search";
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/trips/" + request.getTripId() + "/seats";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Booking failed: " + e.getMessage());
            return "redirect:/trips/" + request.getTripId() + "/seats";
        }
    }

    // ─────────────────────────────────────────────────────────────
    // My Tickets
    // ─────────────────────────────────────────────────────────────

    @GetMapping("/my-tickets")
    @PreAuthorize("hasAnyRole('PASSENGER', 'STAFF', 'ADMIN')")
    public String myTickets(Authentication auth, Model model) {
        try {
            List<TicketResponse> tickets = ticketService.getMyTickets(auth.getName());
            model.addAttribute("tickets", tickets);
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Failed to load tickets: " + e.getMessage());
            model.addAttribute("tickets", List.of());
        }
        return "my-tickets";
    }

    // ─────────────────────────────────────────────────────────────
    // Ticket Lookup
    // ─────────────────────────────────────────────────────────────

    @GetMapping("/tickets/lookup")
    public String ticketLookupPage() {
        return "ticket-lookup";
    }

    @PostMapping("/tickets/lookup")
    public String lookupTicket(
            @RequestParam String ticketCode,
            @RequestParam String phone,
            Model model
    ) {
        model.addAttribute("ticketCode", ticketCode);
        model.addAttribute("phone", phone);
        try {
            TicketLookupRequest request = new TicketLookupRequest();
            request.setTicketCode(ticketCode);
            request.setPhone(phone);
            TicketDetailResponse ticket = ticketService.lookupTicket(request);
            model.addAttribute("ticket", ticket);
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Ticket not found.");
        }
        return "ticket-lookup";
    }

    // ─────────────────────────────────────────────────────────────
    // Cancel Ticket
    // ─────────────────────────────────────────────────────────────

    @PostMapping("/tickets/cancel")
    public String cancelTicket(
            @RequestParam String ticketCode,
            @RequestParam String phone,
            RedirectAttributes redirectAttributes
    ) {
        try {
            ticketService.cancelTicket(ticketCode, phone);
            redirectAttributes.addFlashAttribute("successMessage", "Ticket cancelled successfully.");
        } catch (ResourceNotFoundException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ticket not found.");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to cancel ticket.");
        }
        return "redirect:/tickets/lookup";
    }

    // ─────────────────────────────────────────────────────────────
    // Profile
    // ─────────────────────────────────────────────────────────────

    @GetMapping("/profile")
    @PreAuthorize("hasAnyRole('PASSENGER', 'STAFF', 'ADMIN')")
    public String profilePage(Authentication auth, Model model) {
        UserResponse user = userService.getCurrentUser(auth.getName());
        model.addAttribute("user", user);
        return "profile";
    }

    @PostMapping("/profile")
    @PreAuthorize("hasAnyRole('PASSENGER', 'STAFF', 'ADMIN')")
    public String updateProfile(
            Authentication auth,
            @Valid @ModelAttribute UserProfileRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid profile data.");
            return "redirect:/profile";
        }
        try {
            userService.updateProfile(auth.getName(), request);
            redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully.");
        } catch (ResourceNotFoundException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "User not found.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to update profile.");
        }
        return "redirect:/profile";
    }

    // ─────────────────────────────────────────────────────────────
    // Passenger Dashboard
    // ─────────────────────────────────────────────────────────────

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('PASSENGER', 'STAFF', 'ADMIN')")
    public String passengerDashboard(Authentication auth, Model model) {
        UserResponse user = userService.getCurrentUser(auth.getName());
        List<TicketResponse> tickets = ticketService.getMyTickets(auth.getName());
        long totalTickets = tickets.size();
        long confirmedTickets = tickets.stream()
                .filter(t -> t.getStatus() != null && "PAID".equals(t.getStatus().name()))
                .count();
        long pendingTickets = tickets.stream()
                .filter(t -> t.getStatus() != null && "PENDING".equals(t.getStatus().name()))
                .count();
        model.addAttribute("user", user);
        model.addAttribute("totalTickets", totalTickets);
        model.addAttribute("confirmedTickets", confirmedTickets);
        model.addAttribute("pendingTickets", pendingTickets);
        model.addAttribute("recentTickets", tickets.stream().limit(3).toList());
        return "passenger-dashboard";
    }

}