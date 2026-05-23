package com.microloan.application.dto.request;
import jakarta.validation.constraints.*;
import lombok.*;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class RegisterRequest {
    @NotBlank @Email public String email;
    @NotBlank @Size(min = 8) public String password;
    @NotBlank public String fullName;
    public String phone;
    public String role;
}
