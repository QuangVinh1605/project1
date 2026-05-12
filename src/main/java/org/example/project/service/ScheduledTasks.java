package org.example.project.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class ScheduledTasks {

    private static final Logger log = LoggerFactory.getLogger(ScheduledTasks.class);
    private final TicketCleanupService ticketCleanupService;

    public ScheduledTasks(TicketCleanupService ticketCleanupService) {
        this.ticketCleanupService = ticketCleanupService;
    }

    // Chạy mỗi 10 phút (600000 ms)
    @Scheduled(fixedRate = 600000)
    public void cleanExpiredPendingTickets() {
        log.info("🕒 Running scheduled task: cancel expired pending tickets");
        ticketCleanupService.cancelExpiredPendingTickets();
    }
}