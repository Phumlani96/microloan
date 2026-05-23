// src/api/services/authService.ts
import api from '../axiosClient';
import { AuthResponse, LoginRequest, RegisterRequest } from '../../types';

export const authService = {
  login: (data: LoginRequest) =>
    api.post<AuthResponse>('/auth/login', data).then(r => r.data),

  register: (data: RegisterRequest) =>
    api.post<AuthResponse>('/auth/register', data).then(r => r.data),

  refresh: (refreshToken: string) =>
    api.post<AuthResponse>('/auth/refresh', null, {
      headers: { 'X-Refresh-Token': refreshToken },
    }).then(r => r.data),
};

// ─────────────────────────────────────────────────────────────
// src/api/services/loanService.ts
import api from '../axiosClient';
import { Loan, Repayment } from '../../types';

export const loanService = {
  apply: (amount: number, termMonths: number, purpose: string) =>
    api.post<Loan>('/loans/apply', null, {
      params: { amount, termMonths, purpose },
    }).then(r => r.data),

  getMyLoans: () =>
    api.get<Loan[]>('/loans/me').then(r => r.data),

  getLoan: (id: string) =>
    api.get<Loan>(`/loans/${id}`).then(r => r.data),

  getSchedule: (loanId: string) =>
    api.get<Repayment[]>(`/loans/${loanId}/schedule`).then(r => r.data),

  // Admin
  getPending: () =>
    api.get<Loan[]>('/admin/loans/pending').then(r => r.data),

  approve: (loanId: string, approvedAmount: number, interestRate?: number, notes?: string) =>
    api.post<Loan>(`/admin/loans/${loanId}/approve`, null, {
      params: { approvedAmount, interestRate, notes },
    }).then(r => r.data),

  reject: (loanId: string, reason: string) =>
    api.post<Loan>(`/admin/loans/${loanId}/reject`, null, {
      params: { reason },
    }).then(r => r.data),
};

// ─────────────────────────────────────────────────────────────
// src/api/services/walletService.ts
import api from '../axiosClient';
import { WalletAccount, LedgerTransaction, Page } from '../../types';

export const walletService = {
  getMyWallet: () =>
    api.get<WalletAccount>('/wallet/me').then(r => r.data),

  getLedger: (page = 0, size = 20) =>
    api.get<Page<LedgerTransaction>>('/wallet/ledger', { params: { page, size } })
       .then(r => r.data),
};

// ─────────────────────────────────────────────────────────────
// src/api/services/documentService.ts
import api from '../axiosClient';
import { BankStatementDocument, BankTransaction } from '../../types';

export const documentService = {
  upload: (file: File, year: number, month: number) => {
    const form = new FormData();
    form.append('file', file);
    return api.post<BankStatementDocument>('/documents/upload', form, {
      params: { year, month },
      headers: { 'Content-Type': 'multipart/form-data' },
    }).then(r => r.data);
  },

  getMyDocuments: () =>
    api.get<BankStatementDocument[]>('/documents/me').then(r => r.data),

  getTransactions: (documentId: string) =>
    api.get<BankTransaction[]>(`/documents/${documentId}/transactions`).then(r => r.data),
};

// ─────────────────────────────────────────────────────────────
// src/api/services/affordabilityService.ts
import api from '../axiosClient';
import { AffordabilityProfile, RiskScore } from '../../types';

export const affordabilityService = {
  analyze: () =>
    api.post<AffordabilityProfile>('/affordability/analyze').then(r => r.data),

  getProfile: () =>
    api.get<AffordabilityProfile>('/affordability/me').then(r => r.data),

  getRiskScore: () =>
    api.get<RiskScore>('/risk-score/me').then(r => r.data),
};
