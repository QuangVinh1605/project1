package org.example.project.service;

import org.example.project.dto.*;
import org.example.project.entity.Seat;
import org.example.project.entity.Ticket;
import org.example.project.entity.Trip;
import org.example.project.entity.Users;
import org.example.project.enums.SeatStatus;
import org.example.project.enums.TicketStatus;
import org.example.project.exception.BusinessException;
import org.example.project.exception.ResourceNotFoundException;
import org.example.project.exception.SeatConflictException;
import org.example.project.repository.SeatRepository;
import org.example.project.repository.TicketRepository;
import org.example.project.repository.TripRepository;
import org.example.project.repository.UsersRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TicketService {

    private static final Logger log = LoggerFactory.getLogger(TicketService.class);

    private final TicketRepository ticketRepository;
    private final TripRepository tripRepository;
    private final SeatRepository seatRepository;
    private final UsersRepository usersRepository;
    private final EmailService emailService;       // Gửi email

    public TicketService(TicketRepository ticketRepository,
                         TripRepository tripRepository,
                         SeatRepository seatRepository,
                         UsersRepository usersRepository,
                         EmailService emailService) {
        this.ticketRepository = ticketRepository;
        this.tripRepository = tripRepository;
        this.seatRepository = seatRepository;
        this.usersRepository = usersRepository;
        this.emailService = emailService;
    }

    // ==================== ĐẶT VÉ ====================

    @Transactional
    public TicketResponse bookTicket(TicketBookingRequest request, String username) {
        // 1. Lấy trip
        Trip trip = tripRepository.findById(request.getTripId())
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found"));

        // 2. Lấy seat với pessimistic lock (FOR UPDATE)
        Seat seat = seatRepository.findByIdForUpdate(request.getSeatId())
                .orElseThrow(() -> new ResourceNotFoundException("Seat not found"));

        // 3. Kiểm tra seat thuộc trip
        if (!seat.getTrip().getId().equals(trip.getId())) {
            throw new BusinessException("Seat does not belong to this trip");
        }

        // 4. Kiểm tra ghế đã được đặt trong vé active nào chưa (không dùng DB unique)
        if (ticketRepository.existsBySeatIdAndTripIdAndStatusNot(
                seat.getId(), trip.getId(), TicketStatus.CANCELLED)) {
            throw new SeatConflictException("This seat is already booked for this trip");
        }

        // 5. Kiểm tra ghế còn trống
        if (seat.getStatus() != SeatStatus.AVAILABLE) {
            throw new SeatConflictException("Seat is no longer available");
        }

        // 6. Đánh dấu ghế PENDING (giữ tạm)
        seat.setStatus(SeatStatus.PENDING);
        seatRepository.save(seat);

        // 7. Tạo mã vé ngẫu nhiên
        String ticketCode = "TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        // 8. Lấy thông tin user (nếu đã đăng nhập)
        Users user = null;
        if (username != null && !username.isBlank()) {
            user = usersRepository.findByUsername(username).orElse(null);
        }

        // 9. Tạo và lưu vé
        Ticket ticket = Ticket.builder()
                .ticketCode(ticketCode)
                .passengerName(request.getPassengerName())
                .passengerPhone(request.getPassengerPhone())
                .trip(trip)
                .seat(seat)
                .user(user)
                .status(TicketStatus.PENDING)
                .build();
        ticketRepository.save(ticket);

        log.info("✅ Ticket created: {} for seat {}", ticketCode, seat.getSeatNumber());

        // 10. Gửi email xác nhận (bất đồng bộ, không ảnh hưởng luồng chính)
        sendBookingEmail(ticket, user);


        return mapToResponse(ticket);
    }

    // Gửi email xác nhận đặt vé (chạy nền)
    private void sendBookingEmail(Ticket ticket, Users user) {
        try {
            String email = null;
            if (user != null && user.getProfile() != null) {
                email = user.getProfile().getEmail();
            }
            if (email == null || email.isBlank()) {
                log.warn("⚠️ No email found for user {}, skip sending booking email", (user != null ? user.getUsername() : "guest"));
                return;
            }

            String departure = ticket.getTrip().getRoute().getDepartureLocation().getName();
            String arrival = ticket.getTrip().getRoute().getArrivalLocation().getName();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            String departureTime = ticket.getTrip().getDepartureTime().format(formatter);

            emailService.sendBookingConfirmation(email,
                    ticket.getPassengerName(),
                    ticket.getTicketCode(),
                    departure,
                    arrival,
                    departureTime,
                    ticket.getSeat().getSeatNumber());
        } catch (Exception e) {
            log.error("❌ Failed to send booking email: {}", e.getMessage());
        }
    }

    // Đặt vé với optimistic lock (thử lại nếu conflict)
    @Transactional(noRollbackFor = ObjectOptimisticLockingFailureException.class)
    public TicketResponse bookTicketOptimistic(TicketBookingRequest request, String username) {
        try {
            return bookTicket(request, username);
        } catch (ObjectOptimisticLockingFailureException ex) {
            log.warn("Optimistic lock failed for seat {}", request.getSeatId());
            throw new SeatConflictException("Seat was just booked by another user. Please select another seat.");
        }
    }

    // ==================== LẤY DANH SÁCH VÉ CỦA USER ====================

    @Transactional(readOnly = true)
    public List<TicketResponse> getMyTickets(String username) {
        Users user = usersRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return ticketRepository.findByUserId(user.getId())
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // ==================== TRA CỨU VÉ CÔNG KHAI ====================

    @Transactional(readOnly = true)
    public TicketDetailResponse lookupTicket(TicketLookupRequest request) {
        return ticketRepository.findTicketDetailByCodeAndPhone(request.getTicketCode(), request.getPhone())
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found or phone number mismatch"));
    }

    // ==================== HỦY VÉ (THEO MÃ VÉ + SĐT) ====================

    @Transactional
    public TicketResponse cancelTicket(String ticketCode, String phone) {
        Ticket ticket = ticketRepository.findByTicketCodeAndPhone(ticketCode, phone)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));

        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            throw new BusinessException("Ticket is already cancelled");
        }
        if (ticket.getStatus() == TicketStatus.PAID) {
            throw new BusinessException("Paid tickets cannot be cancelled by passenger. Please contact staff.");
        }

        LocalDateTime departureTime = ticket.getTrip().getDepartureTime();
        if (LocalDateTime.now().isAfter(departureTime.minusHours(12))) {
            throw new BusinessException("Tickets cannot be cancelled within 12 hours before departure.");
        }

        ticket.setStatus(TicketStatus.CANCELLED);
        ticketRepository.save(ticket);

        Seat seat = ticket.getSeat();
        seat.setStatus(SeatStatus.AVAILABLE);
        seatRepository.save(seat);

        log.info("🗑️ Ticket {} cancelled and seat {} released", ticketCode, seat.getSeatNumber());

        // Gửi email thông báo hủy vé
        sendCancellationEmail(ticket);

        return mapToResponse(ticket);
    }

    // Gửi email thông báo hủy vé
    private void sendCancellationEmail(Ticket ticket) {
        try {
            Users user = ticket.getUser();
            String email = (user != null && user.getProfile() != null) ? user.getProfile().getEmail() : null;
            if (email == null || email.isBlank()) {
                log.warn("⚠️ No email found, skip sending cancellation email");
                return;
            }

            String departure = ticket.getTrip().getRoute().getDepartureLocation().getName();
            String arrival = ticket.getTrip().getRoute().getArrivalLocation().getName();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            String departureTime = ticket.getTrip().getDepartureTime().format(formatter);

            emailService.sendTicketCancellation(email,
                    ticket.getPassengerName(),
                    ticket.getTicketCode(),
                    departure,
                    arrival,
                    departureTime,
                    ticket.getSeat().getSeatNumber());
        } catch (Exception e) {
            log.error("❌ Failed to send cancellation email: {}", e.getMessage());
        }
    }

    // ==================== XÁC NHẬN THANH TOÁN (DÙNG SAU KHI TÍCH HỢP PAYMENT) ====================

    @Transactional
    public void confirmPayment(Long ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        if (ticket.getStatus() != TicketStatus.PENDING) {
            throw new BusinessException("Only pending tickets can be confirmed");
        }
        ticket.setStatus(TicketStatus.PAID);
        ticketRepository.save(ticket);

        Seat seat = ticket.getSeat();
        seat.setStatus(SeatStatus.BOOKED);
        seatRepository.save(seat);

        log.info("💰 Payment confirmed for ticket {}", ticket.getTicketCode());
    }

    // ==================== CHUYỂN ĐỔI DTO ====================

    private TicketResponse mapToResponse(Ticket ticket) {
        return TicketResponse.builder()
                .id(ticket.getId())
                .ticketCode(ticket.getTicketCode())
                .passengerName(ticket.getPassengerName())
                .passengerPhone(ticket.getPassengerPhone())
                .tripId(ticket.getTrip() != null ? ticket.getTrip().getId() : null)
                .departureLocation(ticket.getTrip() != null && ticket.getTrip().getRoute() != null &&
                        ticket.getTrip().getRoute().getDepartureLocation() != null ?
                        ticket.getTrip().getRoute().getDepartureLocation().getName() : "N/A")
                .arrivalLocation(ticket.getTrip() != null && ticket.getTrip().getRoute() != null &&
                        ticket.getTrip().getRoute().getArrivalLocation() != null ?
                        ticket.getTrip().getRoute().getArrivalLocation().getName() : "N/A")
                .departureTime(ticket.getTrip() != null ? ticket.getTrip().getDepartureTime() : null)
                .seatNumber(ticket.getSeat() != null ? ticket.getSeat().getSeatNumber() : "N/A")
                .status(ticket.getStatus())
                .createdAt(ticket.getCreatedAt())
                .build();
    }
}