package com.microloan.api.controller;
import com.microloan.application.service.BankStatementService;
import com.microloan.domain.entity.BankStatementDocument;
import com.microloan.infrastructure.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.UUID;

@RestController @RequestMapping("/documents") @RequiredArgsConstructor
@Tag(name = "Bank Statements") @SecurityRequirement(name = "bearerAuth")
public class DocumentController {
    private final BankStatementService bankStatementService;
    private final JwtUtil jwtUtil;

    @PostMapping("/upload")
    @Operation(summary = "Upload bank statement (PDF or CSV)")
    public ResponseEntity<BankStatementDocument> upload(
        @RequestHeader("Authorization") String auth,
        @RequestParam MultipartFile file,
        @RequestParam int year, @RequestParam int month) {
        return ResponseEntity.ok(bankStatementService.upload(uid(auth), file, year, month));
    }

    private UUID uid(String auth) { return jwtUtil.extractUserId(auth.substring(7)); }
}
