package org.example.project.dto;

import lombok.*;
import org.example.project.enums.Role;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {
    private Long id;
    private String username;
    private Role role;
    private String fullName;
    private String phone;
    private String email;
    private String address;
}
