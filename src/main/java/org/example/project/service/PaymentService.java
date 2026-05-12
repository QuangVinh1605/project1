package org.example.project.service;

import org.example.project.dto.PaymentResponse;
import org.example.project.entity.Payment;
import org.example.project.entity.Ticket;
import org.example.project.enums.PaymentStatus;
import org.example.project.repository.PaymentRepository;
import org.example.project.repository.TicketRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final TicketRepository ticketRepository;

    public PaymentService(PaymentRepository paymentRepository, TicketRepository ticketRepository) {
        this.paymentRepository = paymentRepository;
        this.ticketRepository = ticketRepository;
    }

//    @Transactional
//    public PaymentResponse createPayment(PaymentRequest request) {
//        Ticket ticket = ticketRepository.findById(request.getTicketId())
//                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
//
//        Payment payment = Payment.builder()
//                .ticket(ticket)
//                .amount(request.getAmount())
//                .status(PaymentStatus.PENDING)
//                .build();
//        paymentRepository.save(payment);
//
//        return mapToResponse(payment);
//    }

//    public List<TransactionHistoryResponse> getTransactionHistory(Long userId) {
//        List<Payment> payments = paymentRepository.findByUserId(userId);
//        return payments.stream()
//                .map(this::mapToTransactionHistory)
//                .collect(Collectors.toList());
//    }
//
//    public List<TransactionHistoryResponse> getTransactionHistory(Long userId, PaymentStatus status) {
//        List<Payment> payments = paymentRepository.findByUserIdAndStatus(userId, status);
//        return payments.stream()
//                .map(this::mapToTransactionHistory)
//                .collect(Collectors.toList());
//    }
//
//    public List<TransactionHistoryResponse> getAllTransactions() {
//        List<Payment> payments = paymentRepository.findAllByOrderByCreatedAtDesc();
//        return payments.stream()
//                .map(this::mapToTransactionHistory)
//                .collect(Collectors.toList());
//    }
//
//    private PaymentResponse mapToResponse(Payment payment) {
//        return PaymentResponse.builder()
//                .id(payment.getId())
//                .ticketId(payment.getTicket().getId())
//                .amount(payment.getAmount())
//                .status(payment.getStatus())
//                .transactionRef(payment.getTransactionRef())
//                .createdAt(payment.getCreatedAt())
//                .paidAt(payment.getPaidAt())
//                .failureReason(payment.getFailureReason())
//                .build();
//    }
//
//    private TransactionHistoryResponse mapToTransactionHistory(Payment payment) {
//        Ticket ticket = payment.getTicket();
//        return TransactionHistoryResponse.builder()
//                .transactionId(payment.getId())
//                .ticketCode(ticket.getTicketCode())
//                .departureLocation(ticket.getTrip().getRoute().getDepartureLocation().getName())
//                .arrivalLocation(ticket.getTrip().getRoute().getArrivalLocation().getName())
//                .departureTime(ticket.getTrip().getDepartureTime().toString())
//                .seatNumber(ticket.getSeat().getSeatNumber())
//                .passengerName(ticket.getPassengerName())
//                .passengerPhone(ticket.getPassengerPhone())
//                .amount(payment.getAmount())
//                .status(payment.getStatus())
//                .transactionRef(payment.getTransactionRef())
//                .createdAt(payment.getCreatedAt())
//                .paidAt(payment.getPaidAt())
//                .failureReason(payment.getFailureReason())
//                .busLicensePlate(ticket.getTrip().getBus().getLicensePlate())
//                .driverName(ticket.getTrip().getBus().getDriverName())
//                .build();
//    }
}
