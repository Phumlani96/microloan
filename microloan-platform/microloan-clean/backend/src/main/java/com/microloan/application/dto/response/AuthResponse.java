package com.microloan.application.dto.response;
import lombok.*;
import java.util.UUID;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AuthResponse {
    public String accessToken;
    public String refreshToken;
    public UUID userId;
    public String email;
    public String fullName;
    public String role;
    public String tokenType;
}
