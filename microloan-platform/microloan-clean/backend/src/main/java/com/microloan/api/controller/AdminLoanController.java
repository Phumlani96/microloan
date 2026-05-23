package com.microloan.api.controller;
import com.microloan.application.service.LoanService;
import com.microloan.domain.entity.Loan;
import com.microloan.infrastructure.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

@RestController @RequestMapping("/admin/loans") @RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Loans") @SecurityRequirement(name = "bearerAuth")
public class AdminLoanController {
    private final LoanService loanService;
    private final JwtUtil jwtUtil;

    @GetMapping("/pending")
    @Operation(summary = "Get pending applications")
    public ResponseEntity<List<Loan>> getPending() {
        return ResponseEntity.ok(loanService.getPendingLoans());
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a loan")
    public ResponseEntity<Loan> approve(@PathVariable UUID id,
        @RequestHeader("Authorization") String auth,
        @RequestParam BigDecimal approvedAmount,
        @RequestParam(required = false) BigDecimal interestRate,
        @RequestParam(required = false) String notes) {
        return ResponseEntity.ok(loanService.approve(id, uid(auth), approvedAmount, interestRate, notes));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a loan")
    public ResponseEntity<Loan> reject(@PathVariable UUID id,
        @RequestHeader("Authorization") String auth, @RequestParam String reason) {
        return ResponseEntity.ok(loanService.reject(id, uid(auth), reason));
    }

    private UUID uid(String auth) { return jwtUtil.extractUserId(auth.substring(7)); }
}
