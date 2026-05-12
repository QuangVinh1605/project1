package org.example.project.dto;

import lombok.*;
import org.example.project.enums.TicketStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketDetailResponse {
    private String ticketCode;
    private String passengerName;
    private String passengerPhone;
    private TicketStatus status;

    private String departureLocation;
    private String arrivalLocation;
    private LocalDateTime departureTime;
    private BigDecimal price;

    private String busLicensePlate;
    private String driverName;
    private String seatNumber;
}
