package org.example.project.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripResponse {
    private Long id;
    private String departureLocation;
    private String arrivalLocation;
    private String busLicensePlate;
    private String driverName;
    private Integer totalSeats;
    private LocalDateTime departureTime;
    private BigDecimal price;
}
