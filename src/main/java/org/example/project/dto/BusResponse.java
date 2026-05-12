package org.example.project.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusResponse {
    private Long id;
    private String licensePlate;
    private Integer totalSeats;
    private String driverName;
}
