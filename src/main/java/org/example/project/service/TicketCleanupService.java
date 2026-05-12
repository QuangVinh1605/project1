package org.example.project.service;

import lombok.extern.slf4j.Slf4j;
import org.example.project.entity.Seat;
import org.example.project.entity.Ticket;
import org.example.project.enums.SeatStatus;
import org.example.project.enums.TicketStatus;
import org.example.project.repository.SeatRepository;
import org.example.project.repository.TicketRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class TicketCleanupService {

    private final TicketRepository ticketRepository;
    private final SeatRepository seatRepository;

    public TicketCleanupService(TicketRepository ticketRepository, SeatRepository seatRepository) {
        this.ticketRepository = ticketRepository;
        this.seatRepository = seatRepository;
    }

    @Scheduled(fixedRate = 600000) // every 10 minutes
    @Transactional
    public void cancelExpiredPendingTickets() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(30);
        List<Ticket> expired = ticketRepository.findByStatusAndCreatedAtBefore(TicketStatus.PENDING, cutoff);

        log.info("Found {} expired PENDING tickets to cancel", expired.size());

        for (Ticket ticket : expired) {
            ticket.setStatus(TicketStatus.CANCELLED);
            ticketRepository.save(ticket);

            Seat seat = ticket.getSeat();
            seat.setStatus(SeatStatus.AVAILABLE);
            seatRepository.save(seat);

            log.info("Cancelled expired ticket {} and released seat {}", ticket.getTicketCode(), seat.getSeatNumber());
        }
    }
}
