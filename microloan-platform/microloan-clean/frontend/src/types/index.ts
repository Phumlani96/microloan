// src/types/index.ts

export type UserRole = 'ADMIN' | 'BORROWER';

export type LoanStatus = 'PENDING' | 'APPROVED' | 'ACTIVE' | 'COMPLETED' | 'DEFAULTED' | 'REJECTED';
export type RepaymentStatus = 'PENDING' | 'PAID' | 'FAILED' | 'OVERDUE' | 'PARTIAL';
export type RiskLevel = 'LOW_RISK' | 'MEDIUM_RISK' | 'HIGH_RISK';
export type DocumentStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED';
export type TransactionType = 'CREDIT' | 'DEBIT' | 'ADJUSTMENT' | 'REVERSAL';

// ── Auth ──────────────────────────────────────────────────────
export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  userId: string;
  email: string;
  fullName: string;
  role: UserRole;
  tokenType: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
  fullName: string;
  phone?: string;
  role?: UserRole;
}

// ── User ──────────────────────────────────────────────────────
export interface User {
  id: string;
  email: string;
  fullName: string;
  phone?: string;
  role: UserRole;
  active: boolean;
  createdAt: string;
}

// ── Loan ──────────────────────────────────────────────────────
export interface Loan {
  id: string;
  userId: string;
  userFullName?: string;
  requestedAmount: number;
  approvedAmount?: number;
  interestRate?: number;
  termMonths?: number;
  monthlyInstallment?: number;
  outstandingBalance?: number;
  totalRepayable?: number;
  status: LoanStatus;
  purpose: string;
  rejectionReason?: string;
  adminNotes?: string;
  appliedAt: string;
  approvedAt?: string;
  disbursedAt?: string;
  completedAt?: string;
}

export interface LoanApplicationRequest {
  requestedAmount: number;
  termMonths: number;
  purpose: string;
}

// ── Repayment ─────────────────────────────────────────────────
export interface Repayment {
  id: string;
  loanId: string;
  installmentNumber: number;
  dueDate: string;
  principalComponent: number;
  interestComponent: number;
  totalAmount: number;
  paidAmount: number;
  status: RepaymentStatus;
  paidAt?: string;
  retryCount: number;
  failureReason?: string;
}

// ── Wallet & Ledger ───────────────────────────────────────────
export interface WalletAccount {
  id: string;
  userId: string;
  accountNumber: string;
  balance: number;
  currency: string;
  createdAt: string;
}

export interface LedgerTransaction {
  id: string;
  type: TransactionType;
  amount: number;
  balanceBefore: number;
  balanceAfter: number;
  referenceId?: string;
  referenceType?: string;
  description: string;
  createdAt: string;
}

// ── Bank Statements ───────────────────────────────────────────
export interface BankStatementDocument {
  id: string;
  originalFileName: string;
  fileType: 'PDF' | 'CSV';
  fileSizeBytes: number;
  periodMonth: number;
  periodYear: number;
  processingStatus: DocumentStatus;
  transactionsExtracted?: number;
  uploadedAt: string;
  processedAt?: string;
}

export interface BankTransaction {
  id: string;
  transactionDate: string;
  description: string;
  amount: number;
  runningBalance?: number;
  direction: 'CREDIT' | 'DEBIT';
  category: string;
  isSalary: boolean;
  isRecurring: boolean;
  isOverdraft: boolean;
}

// ── Affordability ─────────────────────────────────────────────
export interface AffordabilityProfile {
  id: string;
  avgMonthlyIncome: number;
  avgMonthlyExpenses: number;
  disposableIncome: number;
  maxRepaymentAmount: number;
  maxLoanAmount: number;
  overdraftCount: number;
  monthsAnalyzed: number;
  incomeStabilityScore: number;
  eligible: boolean;
  rejectionReason?: string;
  calculatedAt: string;
}

// ── Risk Score ────────────────────────────────────────────────
export interface RiskScore {
  id: string;
  score: number;
  riskLevel: RiskLevel;
  incomeStability: number;
  overdraftPenalty: number;
  debtRatioScore: number;
  savingsBehavior: number;
  debtRatio: number;
  scoreBreakdown?: string;
  generatedAt: string;
}

// ── Notifications ─────────────────────────────────────────────
export interface Notification {
  id: string;
  type: string;
  title: string;
  message: string;
  read: boolean;
  referenceId?: string;
  sentAt: string;
}

// ── API Wrapper ───────────────────────────────────────────────
export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

// ── Admin Dashboard ───────────────────────────────────────────
export interface AdminStats {
  totalBorrowers: number;
  activeLoans: number;
  pendingApplications: number;
  totalDisbursed: number;
  totalOutstanding: number;
  defaultedLoans: number;
}
