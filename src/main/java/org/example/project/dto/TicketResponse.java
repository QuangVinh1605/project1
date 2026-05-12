package org.example.project.dto;

import lombok.*;
import org.example.project.enums.TicketStatus;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketResponse {
    private Long id;
    private String ticketCode;
    private String passengerName;
    private String passengerPhone;
    private Long tripId;
    private String departureLocation;
    private String arrivalLocation;
    private LocalDateTime departureTime;
    private String seatNumber;
    private TicketStatus status;
    private LocalDateTime createdAt;
}
