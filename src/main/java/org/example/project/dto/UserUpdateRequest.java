package org.example.project.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import org.example.project.enums.Role;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserUpdateRequest {
    @NotNull(message = "User ID is required")
    private Long id;

    private Role role;
}
