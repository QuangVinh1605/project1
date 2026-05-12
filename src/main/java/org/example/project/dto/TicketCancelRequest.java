package org.example.project.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

@Data
public class TicketCancelRequest {
    @NotEmpty(message = "Ticket code is required")
    private String ticketCode;

    @NotEmpty(message = "Phone number is required")
    private String phone;
}