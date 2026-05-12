package org.example.project.service;

import org.example.project.dto.TicketResponse;
import org.example.project.entity.Seat;
import org.example.project.entity.Ticket;
import org.example.project.enums.SeatStatus;
import org.example.project.enums.TicketStatus;
import org.example.project.exception.BusinessException;
import org.example.project.exception.ResourceNotFoundException;
import org.example.project.repository.SeatRepository;
import org.example.project.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StaffService {

    private final TicketRepository ticketRepository;
    private final SeatRepository seatRepository;

    public StaffService(TicketRepository ticketRepository, SeatRepository seatRepository) {
        this.ticketRepository = ticketRepository;
        this.seatRepository = seatRepository;
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getPendingTickets() {
        return ticketRepository.findByStatus(TicketStatus.PENDING).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public TicketResponse confirmPayment(Long ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));

        if (ticket.getStatus() != TicketStatus.PENDING) {
            throw new BusinessException("Only PENDING tickets can be confirmed");
        }

        ticket.setStatus(TicketStatus.PAID);
        ticketRepository.save(ticket);

        Seat seat = ticket.getSeat();
        seat.setStatus(SeatStatus.BOOKED);
        seatRepository.save(seat);

        return mapToResponse(ticket);
    }

    @Transactional
    public TicketResponse cancelPendingTicket(Long ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));

        if (ticket.getStatus() != TicketStatus.PENDING) {
            throw new BusinessException("Only PENDING tickets can be cancelled by staff");
        }

        ticket.setStatus(TicketStatus.CANCELLED);
        ticketRepository.save(ticket);

        Seat seat = ticket.getSeat();
        seat.setStatus(SeatStatus.AVAILABLE);
        seatRepository.save(seat);

        return mapToResponse(ticket);
    }

    private TicketResponse mapToResponse(Ticket ticket) {
        return TicketResponse.builder()
                .id(ticket.getId())
                .ticketCode(ticket.getTicketCode())
                .passengerName(ticket.getPassengerName())
                .passengerPhone(ticket.getPassengerPhone())
                .tripId(ticket.getTrip().getId())
                .departureLocation(ticket.getTrip().getRoute().getDepartureLocation().getName())
                .arrivalLocation(ticket.getTrip().getRoute().getArrivalLocation().getName())
                .departureTime(ticket.getTrip().getDepartureTime())
                .seatNumber(ticket.getSeat().getSeatNumber())
                .status(ticket.getStatus())
                .createdAt(ticket.getCreatedAt())
                .build();
    }
}
