package org.example.project.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripSearchRequest {
    @NotNull(message = "Departure location is required")
    private Long departureLocationId;

    @NotNull(message = "Arrival location is required")
    private Long arrivalLocationId;

    @NotNull(message = "Date is required")
    private LocalDate date;
}
