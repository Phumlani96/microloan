package com.microloan.application.service;
import com.microloan.application.dto.request.LoginRequest;
import com.microloan.application.dto.request.RegisterRequest;
import com.microloan.application.dto.response.AuthResponse;
import com.microloan.domain.entity.*;
import com.microloan.domain.enums.UserRole;
import com.microloan.domain.repository.*;
import com.microloan.infrastructure.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service @RequiredArgsConstructor @Slf4j
public class AuthService {
    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.email))
            throw new IllegalArgumentException("Email already registered: " + req.email);
        User user = User.builder()
            .email(req.email)
            .passwordHash(passwordEncoder.encode(req.password))
            .fullName(req.fullName)
            .phone(req.phone)
            .role(req.role != null ? UserRole.valueOf(req.role) : UserRole.BORROWER)
            .active(true).build();
        user = userRepository.save(user);
        WalletAccount wallet = WalletAccount.builder()
            .user(user).accountNumber(generateAccountNumber()).build();
        walletRepository.save(wallet);
        log.info("Registered user: {} ({})", user.getEmail(), user.getRole());
        return buildResponse(user, jwtUtil.generateToken(toUd(user), user.getId(), user.getRole().name()),
            jwtUtil.generateRefreshToken(toUd(user)));
    }

    public AuthResponse login(LoginRequest req) {
        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email, req.password));
        } catch (Exception e) { throw new BadCredentialsException("Invalid email or password"); }
        User user = userRepository.findByEmail(req.email)
            .orElseThrow(() -> new BadCredentialsException("User not found"));
        return buildResponse(user, jwtUtil.generateToken(toUd(user), user.getId(), user.getRole().name()),
            jwtUtil.generateRefreshToken(toUd(user)));
    }

    public AuthResponse refresh(String refreshToken) {
        String email = jwtUtil.extractUsername(refreshToken);
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        return buildResponse(user, jwtUtil.generateToken(toUd(user), user.getId(), user.getRole().name()), refreshToken);
    }

    private UserDetails toUd(User u) {
        return new org.springframework.security.core.userdetails.User(
            u.getEmail(), u.getPasswordHash(),
            List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())));
    }

    private AuthResponse buildResponse(User u, String token, String refresh) {
        return AuthResponse.builder().accessToken(token).refreshToken(refresh)
            .userId(u.getId()).email(u.getEmail()).fullName(u.getFullName())
            .role(u.getRole().name()).tokenType("Bearer").build();
    }

    private String generateAccountNumber() {
        return "MLW-" + String.format("%08d", (long)(Math.random() * 100_000_000));
    }
}
