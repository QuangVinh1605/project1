package org.example.project.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RouteRequest {
    @NotNull(message = "Departure location ID is required")
    private Long departureLocationId;

    @NotNull(message = "Arrival location ID is required")
    private Long arrivalLocationId;
}
