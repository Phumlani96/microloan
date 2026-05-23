package com.microloan.config;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.*;
import io.swagger.v3.oas.models.security.*;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${server.servlet.context-path:/api}")
    private String contextPath;

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("MicroLend API")
                .description("""
                    ## Microfinance Lending Platform API

                    Production-ready REST API for the MicroLend microfinance platform.

                    ### Key Features
                    - **JWT Authentication** — Bearer token auth for all protected endpoints
                    - **Bank Statement Analysis** — Upload PDF/CSV statements for automated income analysis
                    - **Affordability Engine** — Rule-based loan eligibility scoring (no credit bureau)
                    - **Risk Scoring** — Internal 0–100 risk score with LOW/MEDIUM/HIGH classification
                    - **Loan Lifecycle** — PENDING → APPROVED → ACTIVE → COMPLETED/DEFAULTED
                    - **Immutable Ledger** — Append-only wallet ledger for full audit trail
                    - **Auto Direct Debit** — Scheduled repayment collection via Spring Scheduler

                    ### Authentication
                    1. Call `POST /auth/register` to create an account
                    2. Call `POST /auth/login` with your credentials
                    3. Copy the `accessToken` from the response
                    4. Click **Authorize** below and enter: `Bearer {accessToken}`
                    """)
                .version("1.0.0")
                .contact(new Contact()
                    .name("MicroLend Engineering")
                    .email("dev@microlend.com"))
                .license(new License()
                    .name("Proprietary")
                    .url("https://microlend.com/terms")))
            .servers(List.of(
                new Server().url("http://localhost:8080/api").description("Local development"),
                new Server().url("https://api.microlend.com").description("Production")
            ))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
            .components(new Components()
                .addSecuritySchemes("bearerAuth",
                    new SecurityScheme()
                        .name("bearerAuth")
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Enter your JWT access token (without 'Bearer' prefix)")));
    }
}
