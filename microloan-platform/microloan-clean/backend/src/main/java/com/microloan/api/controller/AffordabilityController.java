package com.microloan.api.controller;
import com.microloan.application.service.AffordabilityEngine;
import com.microloan.application.service.RiskScoringEngine;
import com.microloan.domain.entity.*;
import com.microloan.domain.repository.*;
import com.microloan.infrastructure.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController @RequiredArgsConstructor
@Tag(name = "Affordability & Risk") @SecurityRequirement(name = "bearerAuth")
public class AffordabilityController {
    private final AffordabilityEngine affordabilityEngine;
    private final AffordabilityRepository affordabilityRepository;
    private final RiskScoreRepository riskScoreRepository;
    private final JwtUtil jwtUtil;

    @PostMapping("/affordability/analyze")
    @Operation(summary = "Run affordability analysis")
    public ResponseEntity<AffordabilityProfile> analyze(@RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(affordabilityEngine.calculateAndSave(uid(auth)));
    }

    @GetMapping("/affordability/me")
    @Operation(summary = "Get latest affordability profile")
    public ResponseEntity<AffordabilityProfile> getProfile(@RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(affordabilityRepository.findTopByUserIdOrderByCalculatedAtDesc(uid(auth))
            .orElseThrow(() -> new IllegalStateException("No affordability profile. Run analysis first.")));
    }

    @GetMapping("/risk-score/me")
    @Operation(summary = "Get current risk score")
    public ResponseEntity<RiskScore> getRiskScore(@RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(riskScoreRepository.findTopByUserIdOrderByGeneratedAtDesc(uid(auth))
            .orElseThrow(() -> new IllegalStateException("No risk score. Run affordability analysis first.")));
    }

    private UUID uid(String auth) { return jwtUtil.extractUserId(auth.substring(7)); }
}
