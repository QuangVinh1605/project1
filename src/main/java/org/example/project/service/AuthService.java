package org.example.project.service;

import org.example.project.dto.LoginRequest;
import org.example.project.dto.RegisterRequest;
import org.example.project.dto.UserResponse;
import org.example.project.entity.UserProfile;
import org.example.project.entity.Users;
import org.example.project.enums.Role;
import org.example.project.exception.BusinessException;
import org.example.project.repository.UserProfileRepository;
import org.example.project.repository.UsersRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsersRepository usersRepository;
    private final UserProfileRepository userProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    public AuthService(UsersRepository usersRepository,
                      UserProfileRepository userProfileRepository,
                      PasswordEncoder passwordEncoder,
                      AuthenticationManager authenticationManager) {
        this.usersRepository = usersRepository;
        this.userProfileRepository = userProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (usersRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException("Username already exists");
        }
        if (userProfileRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException("Email already exists");
        }
        if (userProfileRepository.existsByPhone(request.getPhone())) {
            throw new BusinessException("Phone number already exists");
        }

        Users user = Users.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.PASSENGER)
                .build();
        usersRepository.save(user);

        UserProfile profile = UserProfile.builder()
                .user(user)
                .fullName(request.getFullName())
                .phone(request.getPhone())
                .email(request.getEmail())
                .build();
        userProfileRepository.save(profile);

        return mapToUserResponse(user, profile);
    }

    public UserResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        Users user = usersRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException("User not found"));
        return mapToUserResponse(user, user.getProfile());
    }

    private UserResponse mapToUserResponse(Users user, UserProfile profile) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .fullName(profile.getFullName())
                .phone(profile.getPhone())
                .email(profile.getEmail())
                .build();
    }
}
