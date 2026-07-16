package com.logistics.trackingsystem.service;

import com.logistics.trackingsystem.dto.request.LoginRequest;
import com.logistics.trackingsystem.dto.request.RegisterRequest;
import com.logistics.trackingsystem.dto.response.JwtResponse;
import com.logistics.trackingsystem.entity.User;
import com.logistics.trackingsystem.exception.DuplicateResourceException;
import com.logistics.trackingsystem.repository.UserRepository;
import com.logistics.trackingsystem.security.JwtUtil;
import com.logistics.trackingsystem.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException("Username already taken: " + request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered: " + request.getEmail());
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .roles(request.getRoles())
                .build();

        userRepository.save(user);
        log.info("New user registered: {}", user.getUsername());
    }

    public JwtResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        String token = jwtUtil.generateToken(principal.getUsername());

        log.info("User logged in: {}", principal.getUsername());

        return JwtResponse.builder()
                .token(token)
                .username(principal.getUsername())
                .roles(principal.getAuthorities().stream()
                        .map(Object::toString)
                        .collect(Collectors.toSet()))
                .build();
    }
}