package com.microloan.api.controller;
import com.microloan.application.service.LoanService;
import com.microloan.domain.entity.Loan;
import com.microloan.domain.entity.Repayment;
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

@RestController @RequestMapping("/loans") @RequiredArgsConstructor
@Tag(name = "Loans") @SecurityRequirement(name = "bearerAuth")
public class LoanController {
    private final LoanService loanService;
    private final JwtUtil jwtUtil;

    @PostMapping("/apply")
    @Operation(summary = "Apply for a loan")
    public ResponseEntity<Loan> apply(@RequestHeader("Authorization") String auth,
        @RequestParam BigDecimal amount, @RequestParam Integer termMonths, @RequestParam String purpose) {
        return ResponseEntity.ok(loanService.apply(uid(auth), amount, termMonths, purpose));
    }

    @GetMapping("/me")
    @Operation(summary = "Get my loans")
    public ResponseEntity<List<Loan>> myLoans(@RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(loanService.getUserLoans(uid(auth)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get loan details")
    public ResponseEntity<Loan> getLoan(@PathVariable UUID id) {
        return ResponseEntity.ok(loanService.findById(id));
    }

    @GetMapping("/{id}/schedule")
    @Operation(summary = "Get repayment schedule")
    public ResponseEntity<?> getSchedule(@PathVariable UUID id) {
        return ResponseEntity.ok(loanService.findById(id).getRepayments());
    }

    private UUID uid(String auth) { return jwtUtil.extractUserId(auth.substring(7)); }
}
