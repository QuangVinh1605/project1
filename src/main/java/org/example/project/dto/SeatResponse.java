package org.example.project.dto;

import lombok.*;
import org.example.project.enums.SeatStatus;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeatResponse {
    private Long id;
    private String seatNumber;
    private SeatStatus status;
    private Integer seatRow;
    private Integer seatColumn;
}
