package org.example.project.config;

import org.springframework.boot.security.autoconfigure.web.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, RoleBasedAuthenticationSuccessHandler successHandler) throws Exception {
        http
            .csrf(csrf -> csrf.ignoringRequestMatchers("/login", "/register", "/tickets/lookup", "/trips/search"))
            .authorizeHttpRequests(auth -> auth
                // Static resources
                .requestMatchers(PathRequest.toStaticResources().atCommonLocations()).permitAll()
                // Public pages
                .requestMatchers("/", "/login", "/register", "/error", "/favicon.ico").permitAll()
                // Public trip search and ticket lookup
                .requestMatchers("/trips/search", "/trips/*/seats", "/tickets/lookup").permitAll()
                // Admin only
                .requestMatchers("/admin/**").hasRole("ADMIN")
                // Staff + Admin
                .requestMatchers("/staff/**").hasAnyRole("STAFF", "ADMIN")
                // Authenticated users
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .successHandler(successHandler)
                .permitAll()
            );

        return http.build();
    }
}
