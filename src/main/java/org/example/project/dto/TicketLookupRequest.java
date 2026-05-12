package org.example.project.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketLookupRequest {
    @NotBlank(message = "Ticket code is required")
    private String ticketCode;

    @NotBlank(message = "Phone is required")
    private String phone;
}
