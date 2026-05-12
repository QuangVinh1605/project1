package org.example.project.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RouteResponse {
    private Long id;
    private String departureLocation;
    private String arrivalLocation;
    private Long departureLocationId;   // mới
    private Long arrivalLocationId;
}
