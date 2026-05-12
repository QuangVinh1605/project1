package org.example.project.service;

import org.example.project.dto.UserProfileRequest;
import org.example.project.dto.UserResponse;
import org.example.project.entity.UserProfile;
import org.example.project.entity.Users;
import org.example.project.exception.ResourceNotFoundException;
import org.example.project.repository.UsersRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UsersRepository usersRepository;

    public UserService(UsersRepository usersRepository) {
        this.usersRepository = usersRepository;
    }

    public UserResponse getCurrentUser(String username) {
        Users user = usersRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return mapToResponse(user);
    }

    @Transactional
    public UserResponse updateProfile(String username, UserProfileRequest request) {
        Users user = usersRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UserProfile profile = user.getProfile();
        profile.setFullName(request.getFullName());
        profile.setPhone(request.getPhone());
        profile.setEmail(request.getEmail());
        profile.setAddress(request.getAddress());
        return mapToResponse(user);
    }

    private UserResponse mapToResponse(Users user) {
        UserProfile p = user.getProfile();
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .fullName(p.getFullName())
                .phone(p.getPhone())
                .email(p.getEmail())
                .address(p.getAddress())
                .build();
    }
}
