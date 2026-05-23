# 🏦 MicroLend — Production-Ready Microloan Management System

A full-stack microfinance lending platform built with **Java 17 + Spring Boot** backend and **React + TypeScript** frontend. No credit bureau integration — uses bank statement analysis, affordability scoring, and internal risk scoring.

---

## 🏗️ Architecture Overview

```
┌─────────────────────────────────────────────────────────────┐
│                     React + TypeScript                       │
│   Login │ Dashboard │ Upload │ Affordability │ Apply │ Admin │
└───────────────────────┬─────────────────────────────────────┘
                        │ HTTPS / JWT
┌───────────────────────▼─────────────────────────────────────┐
│              Spring Boot REST API (Port 8080)                │
│                                                              │
│  ┌─────────────┐  ┌──────────────┐  ┌──────────────────┐   │
│  │ AuthService │  │ LoanService  │  │ AffordabilityEng │   │
│  │ JwtUtil     │  │ WalletService│  │ RiskScoringEng   │   │
│  └─────────────┘  └──────────────┘  └──────────────────┘   │
│                                                              │
│  ┌──────────────────┐  ┌──────────────────────────────────┐ │
│  │BankStatementSvc  │  │ RepaymentScheduler (@Scheduled)  │ │
│  │ PDF/CSV Parser   │  │ Auto-debit on due dates          │ │
│  └──────────────────┘  └──────────────────────────────────┘ │
└───────────────────────┬─────────────────────────────────────┘
                        │ JPA / Hibernate
┌───────────────────────▼─────────────────────────────────────┐
│                    PostgreSQL Database                        │
│                                                              │
│  users │ loans │ repayments │ wallet_accounts               │
│  ledger_transactions (IMMUTABLE) │ bank_statement_documents  │
│  bank_transactions │ affordability_profiles │ risk_scores    │
│  notifications │ audit_log                                   │
└─────────────────────────────────────────────────────────────┘
```

---

## 🚀 Quick Start

### Prerequisites
- Java 17+
- Node.js 20+
- Docker + Docker Compose
- PostgreSQL 16+ (or use Docker)

### Option 1 — Docker Compose (recommended)
```bash
git clone https://github.com/your-org/microlend.git
cd microlend

# Copy env file and configure
cp .env.example .env

# Start everything (DB + backend + frontend)
docker-compose up -d

# View logs
docker-compose logs -f backend
```

Access:
- Frontend: http://localhost:3000
- Backend API: http://localhost:8080/api
- Swagger UI: http://localhost:8080/api/swagger-ui.html
- pgAdmin: http://localhost:5050 (dev profile only)

### Option 2 — Manual Setup

**Backend:**
```bash
cd backend

# Set environment variables
export DB_USERNAME=microloan
export DB_PASSWORD=microloan_pass
export JWT_SECRET=YourSuperSecretKeyHere

# Run
mvn spring-boot:run
```

**Frontend:**
```bash
cd frontend
npm install
npm start
```

---

## 🔑 Default Credentials

| Role    | Email                  | Password     |
|---------|------------------------|--------------|
| Admin   | admin@microlend.com    | Admin@12345  |

---

## 📁 Project Structure

```
microloan/
├── backend/
│   ├── src/main/java/com/microloan/
│   │   ├── api/controller/         # REST controllers + exception handler
│   │   ├── application/
│   │   │   ├── service/            # Business logic
│   │   │   │   ├── AffordabilityEngine.java
│   │   │   │   ├── RiskScoringEngine.java
│   │   │   │   ├── BankStatementService.java
│   │   │   │   ├── LoanService.java
│   │   │   │   ├── WalletService.java
│   │   │   │   └── NotificationService.java
│   │   │   └── dto/                # Request/Response DTOs
│   │   ├── config/                 # Security, OpenAPI, CORS
│   │   ├── domain/
│   │   │   ├── entity/             # JPA entities (11 entities)
│   │   │   ├── repository/         # Spring Data repositories
│   │   │   └── enums/              # All enumerations
│   │   └── infrastructure/
│   │       ├── scheduler/          # RepaymentScheduler (cron)
│   │       ├── security/           # JWT filter + utility
│   │       └── notification/       # Email notifications
│   ├── src/main/resources/
│   │   ├── application.properties
│   │   └── db/migration/
│   │       └── V1__initial_schema.sql   # Flyway migration
│   ├── src/test/                   # JUnit 5 unit tests
│   └── Dockerfile
│
└── frontend/
    ├── src/
    │   ├── api/
    │   │   ├── axiosClient.ts      # JWT interceptor + auto-refresh
    │   │   └── services/           # All API service methods
    │   ├── components/layout/      # Sidebar, AppLayout
    │   ├── context/AuthContext.tsx # JWT auth state
    │   ├── hooks/                  # useLoanCalculator, useAffordability
    │   ├── pages/
    │   │   ├── Login.tsx / Register.tsx
    │   │   ├── Dashboard.tsx
    │   │   ├── BankStatementUpload.tsx
    │   │   ├── AffordabilityReport.tsx
    │   │   ├── LoanApplication.tsx
    │   │   ├── LoanDetails.tsx
    │   │   ├── WalletLedger.tsx
    │   │   ├── RepaymentTracking.tsx
    │   │   ├── Reports.tsx
    │   │   └── admin/AdminReview.tsx
    │   └── types/index.ts          # All TypeScript interfaces
    ├── Dockerfile
    └── nginx.conf
```

---

## 🧪 Running Tests

```bash
cd backend

# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=AffordabilityEngineTest

# Run with coverage
mvn test jacoco:report
open target/site/jacoco/index.html
```

Test classes:
- `AffordabilityEngineTest` — income calculation, eligibility decisions
- `RiskScoringEngineTest` — risk level classification
- `LoanServiceTest` — loan application, PMT calculation, admin approval
- `WalletServiceTest` — balance operations, insufficient funds handling
- `BankStatementParserTest` — transaction classifier (parameterized)

---

## 🔌 API Endpoints

| Method | Endpoint                          | Auth     | Description                        |
|--------|-----------------------------------|----------|------------------------------------|
| POST   | /auth/register                    | Public   | Register borrower or admin         |
| POST   | /auth/login                       | Public   | Login and receive JWT              |
| POST   | /auth/refresh                     | Public   | Refresh access token               |
| GET    | /wallet/me                        | User     | Get wallet balance                 |
| GET    | /wallet/ledger                    | User     | Paginated immutable ledger         |
| POST   | /documents/upload                 | User     | Upload PDF/CSV bank statement      |
| GET    | /documents/me                     | User     | List uploaded statements           |
| POST   | /affordability/analyze            | User     | Run affordability analysis         |
| GET    | /affordability/me                 | User     | Get latest affordability profile   |
| GET    | /risk-score/me                    | User     | Get current risk score             |
| POST   | /loans/apply                      | User     | Apply for a loan                   |
| GET    | /loans/me                         | User     | List my loans                      |
| GET    | /loans/{id}                       | User     | Get loan details                   |
| GET    | /loans/{id}/schedule              | User     | Get repayment schedule             |
| GET    | /admin/loans/pending              | Admin    | View all pending applications      |
| POST   | /admin/loans/{id}/approve         | Admin    | Approve a loan                     |
| POST   | /admin/loans/{id}/reject          | Admin    | Reject a loan                      |

---

## ⚙️ Environment Variables

| Variable          | Description                          | Default                 |
|-------------------|--------------------------------------|-------------------------|
| DB_USERNAME       | PostgreSQL username                  | microloan               |
| DB_PASSWORD       | PostgreSQL password                  | microloan_pass          |
| JWT_SECRET        | JWT signing key (min 256 bits)       | (required)              |
| FILE_ENC_KEY      | Upload encryption key                | (required)              |
| MAIL_HOST         | SMTP host                            | smtp.gmail.com          |
| MAIL_USER         | SMTP username                        | —                       |
| MAIL_PASS         | SMTP password                        | —                       |
| UPLOAD_DIR        | Bank statement storage path          | /var/microloan/uploads  |

---

## 🔐 Security Features

- **BCrypt** password hashing (strength 12)
- **JWT** stateless authentication with refresh token support
- **Role-based access control** (RBAC) via `@PreAuthorize`
- **Immutable ledger** enforced at DB level (PostgreSQL RULE)
- **Optimistic locking** on WalletAccount to prevent race conditions
- **File validation** — type and size enforcement
- **CORS** configured for allowed origins only
- **Audit log** table for all sensitive operations
- **Async processing** — bank statement parsing doesn't block upload

---

## 📊 Business Rules

| Rule                          | Value         |
|-------------------------------|---------------|
| Max repayment ratio           | 30% of disposable income |
| Min income threshold          | R5,000/month  |
| Max overdrafts allowed        | 2             |
| Min income stability score    | 30/100        |
| Max retry attempts (debit)    | 3             |
| Bank statement history needed | 3–6 months    |
| Default interest rate         | 18% p.a.      |
| Max loan term                 | 60 months     |

---

## 🗄️ Database Notes

- **Flyway** manages all schema migrations (`V1__initial_schema.sql`)
- **Ledger is truly immutable** — PostgreSQL RULES prevent UPDATE/DELETE
- **Optimistic locking** on `wallet_accounts.version` prevents double-spend
- All monetary values use `NUMERIC(15,2)` — never floating point
- All IDs are UUID (generated server-side)
- All timestamps are stored as UTC
