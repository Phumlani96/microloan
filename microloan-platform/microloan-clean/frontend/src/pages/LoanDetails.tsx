// src/pages/LoanDetails.tsx
import React, { useEffect, useState } from 'react';
import { Loan } from '../types';
import { loanService } from '../api/services/index';

const fmt = (n?: number) => n != null ? `R ${n.toLocaleString('en-ZA', { minimumFractionDigits: 2 })}` : '—';

const STATUS_STYLES: Record<string, string> = {
  PENDING:   'bg-yellow-100 text-yellow-800',
  APPROVED:  'bg-blue-100 text-blue-800',
  ACTIVE:    'bg-green-100 text-green-800',
  COMPLETED: 'bg-gray-100 text-gray-600',
  DEFAULTED: 'bg-red-100 text-red-800',
  REJECTED:  'bg-red-100 text-red-700',
};

const LoanDetails: React.FC = () => {
  const [loans, setLoans] = useState<Loan[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    loanService.getMyLoans()
      .then(setLoans)
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  if (loading) return (
    <div className="flex items-center justify-center py-24 text-gray-400 text-sm">
      <div className="w-5 h-5 border-2 border-blue-500 border-t-transparent rounded-full animate-spin mr-3" />
      Loading loans...
    </div>
  );

  return (
    <div className="max-w-4xl mx-auto space-y-5">
      <div>
        <h1 className="text-2xl font-semibold text-gray-900">My Loans</h1>
        <p className="text-sm text-gray-500 mt-1">{loans.length} loan{loans.length !== 1 ? 's' : ''} in total</p>
      </div>

      {loans.length === 0 ? (
        <div className="bg-white border border-gray-200 rounded-xl p-12 text-center">
          <p className="text-gray-400 text-sm mb-3">No loan applications yet.</p>
          <a href="/apply" className="text-blue-600 text-sm font-medium hover:underline">Apply for your first loan →</a>
        </div>
      ) : (
        loans.map(loan => {
          const progress = loan.approvedAmount && loan.outstandingBalance != null
            ? ((loan.approvedAmount - loan.outstandingBalance) / loan.approvedAmount) * 100
            : 0;

          return (
            <div key={loan.id} className="bg-white border border-gray-200 rounded-xl overflow-hidden">
              <div className="px-5 py-4 flex items-start justify-between gap-4">
                <div className="flex-1">
                  <div className="flex items-center gap-3 mb-1">
                    <h2 className="text-sm font-semibold text-gray-900">{loan.purpose}</h2>
                    <span className={`px-2 py-0.5 rounded-full text-xs font-medium ${STATUS_STYLES[loan.status] ?? 'bg-gray-100 text-gray-600'}`}>
                      {loan.status}
                    </span>
                  </div>
                  <p className="text-xs text-gray-400">
                    Applied {new Date(loan.appliedAt).toLocaleDateString('en-ZA', { day: 'numeric', month: 'long', year: 'numeric' })}
                    {loan.approvedAt && ` · Approved ${new Date(loan.approvedAt).toLocaleDateString('en-ZA', { day: 'numeric', month: 'short' })}`}
                  </p>

                  {loan.status === 'REJECTED' && loan.rejectionReason && (
                    <p className="text-xs text-red-600 mt-1">Reason: {loan.rejectionReason}</p>
                  )}
                </div>
                <div className="text-right flex-shrink-0">
                  <p className="text-2xl font-bold text-gray-900">{fmt(loan.approvedAmount ?? loan.requestedAmount)}</p>
                  <p className="text-xs text-gray-400 mt-0.5">
                    {loan.approvedAmount ? 'Approved' : 'Requested'}
                  </p>
                </div>
              </div>

              {['ACTIVE', 'COMPLETED'].includes(loan.status) && (
                <div className="px-5 pb-4">
                  <div className="h-2 bg-gray-100 rounded-full overflow-hidden">
                    <div className="h-full bg-blue-600 rounded-full" style={{ width: `${progress}%` }} />
                  </div>
                  <div className="flex justify-between text-xs text-gray-400 mt-1">
                    <span>Outstanding: {fmt(loan.outstandingBalance)}</span>
                    <span>{Math.round(progress)}% repaid</span>
                  </div>
                </div>
              )}

              <div className="border-t border-gray-100 bg-gray-50 px-5 py-2.5 flex gap-6 text-xs text-gray-500">
                {loan.interestRate && <span>Interest: {(loan.interestRate * 100).toFixed(0)}% p.a.</span>}
                {loan.termMonths && <span>Term: {loan.termMonths} months</span>}
                {loan.monthlyInstallment && <span>Monthly: {fmt(loan.monthlyInstallment)}</span>}
                {loan.totalRepayable && <span>Total repayable: {fmt(loan.totalRepayable)}</span>}
              </div>
            </div>
          );
        })
      )}
    </div>
  );
};

export default LoanDetails;
