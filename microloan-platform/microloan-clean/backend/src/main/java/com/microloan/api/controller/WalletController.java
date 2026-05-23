package com.microloan.api.controller;
import com.microloan.application.service.WalletService;
import com.microloan.domain.entity.*;
import com.microloan.infrastructure.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController @RequestMapping("/wallet") @RequiredArgsConstructor
@Tag(name = "Wallet & Ledger") @SecurityRequirement(name = "bearerAuth")
public class WalletController {
    private final WalletService walletService;
    private final JwtUtil jwtUtil;

    @GetMapping("/me")
    @Operation(summary = "Get wallet balance")
    public ResponseEntity<WalletAccount> getWallet(@RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(walletService.getWallet(uid(auth)));
    }

    @GetMapping("/ledger")
    @Operation(summary = "Get paginated ledger")
    public ResponseEntity<?> getLedger(@RequestHeader("Authorization") String auth,
        @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(walletService.getLedger(uid(auth), PageRequest.of(page, size)));
    }

    private UUID uid(String auth) { return jwtUtil.extractUserId(auth.substring(7)); }
}
