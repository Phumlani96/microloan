// src/pages/admin/AdminReview.tsx
import React, { useEffect, useState } from 'react';
import { Loan } from '../../types';
import { loanService } from '../../api/services/index';

const fmt = (n?: number) => n != null
  ? `R ${n.toLocaleString('en-ZA', { minimumFractionDigits: 2 })}`
  : '—';

const RISK_BADGE: Record<string, string> = {
  LOW_RISK: 'bg-green-100 text-green-800',
  MEDIUM_RISK: 'bg-yellow-100 text-yellow-800',
  HIGH_RISK: 'bg-red-100 text-red-800',
};

interface DecisionModal {
  loan: Loan;
  action: 'approve' | 'reject';
}

const AdminReview: React.FC = () => {
  const [loans, setLoans] = useState<Loan[]>([]);
  const [loading, setLoading] = useState(true);
  const [modal, setModal] = useState<DecisionModal | null>(null);
  const [approvedAmount, setApprovedAmount] = useState('');
  const [rejectionReason, setRejectionReason] = useState('');
  const [adminNotes, setAdminNotes] = useState('');
  const [processing, setProcessing] = useState(false);
  const [toast, setToast] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    try {
      const data = await loanService.getPending();
      setLoans(data);
    } catch {
      // handle
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const showToast = (msg: string) => {
    setToast(msg);
    setTimeout(() => setToast(null), 3500);
  };

  const openApprove = (loan: Loan) => {
    setApprovedAmount(String(loan.requestedAmount));
    setModal({ loan, action: 'approve' });
  };

  const openReject = (loan: Loan) => {
    setRejectionReason('');
    setModal({ loan, action: 'reject' });
  };

  const handleDecision = async () => {
    if (!modal) return;
    setProcessing(true);
    try {
      if (modal.action === 'approve') {
        await loanService.approve(modal.loan.id, Number(approvedAmount), undefined, adminNotes);
        showToast(`Loan approved and disbursed for ${modal.loan.userFullName ?? 'borrower'}`);
      } else {
        await loanService.reject(modal.loan.id, rejectionReason);
        showToast('Loan application rejected');
      }
      setModal(null);
      load();
    } catch (e: any) {
      showToast(e?.response?.data?.message || 'Decision failed');
    } finally {
      setProcessing(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-gray-900">Admin Loan Review</h1>
          <p className="text-sm text-gray-500 mt-1">Review and approve or reject loan applications.</p>
        </div>
        <div className="flex items-center gap-2">
          <span className="px-3 py-1.5 bg-yellow-100 text-yellow-800 text-sm font-medium rounded-full">
            {loans.length} pending
          </span>
          <button
            onClick={load}
            className="px-3 py-1.5 border border-gray-200 rounded-lg text-sm hover:bg-gray-50"
          >
            Refresh
          </button>
        </div>
      </div>

      {loading ? (
        <div className="text-center py-12 text-gray-400 text-sm">Loading applications...</div>
      ) : loans.length === 0 ? (
        <div className="text-center py-12 bg-white border border-gray-200 rounded-xl text-gray-400 text-sm">
          No pending applications. All caught up!
        </div>
      ) : (
        <div className="space-y-4">
          {loans.map(loan => (
            <div key={loan.id} className="bg-white border border-gray-200 rounded-xl overflow-hidden">
              <div className="px-5 py-4 flex items-start justify-between gap-4">

                {/* Left: Borrower info */}
                <div className="flex items-start gap-4 flex-1">
                  <div className="w-10 h-10 bg-blue-100 rounded-full flex items-center justify-center
                                  text-blue-700 font-semibold text-sm flex-shrink-0">
                    {(loan.userFullName ?? 'U').charAt(0).toUpperCase()}
                  </div>
                  <div>
                    <p className="text-sm font-semibold text-gray-900">{loan.userFullName ?? 'Borrower'}</p>
                    <p className="text-xs text-gray-500 mt-0.5">
                      Applied {new Date(loan.appliedAt).toLocaleDateString('en-ZA')} ·
                      Purpose: {loan.purpose}
                    </p>
                  </div>
                </div>

                {/* Middle: Loan details */}
                <div className="grid grid-cols-4 gap-6 flex-1">
                  <div>
                    <p className="text-xs text-gray-500">Requested</p>
                    <p className="text-sm font-semibold text-gray-900 mt-0.5">{fmt(loan.requestedAmount)}</p>
                  </div>
                  <div>
                    <p className="text-xs text-gray-500">Term</p>
                    <p className="text-sm font-semibold text-gray-900 mt-0.5">{loan.termMonths ?? '—'} months</p>
                  </div>
                  <div>
                    <p className="text-xs text-gray-500">Risk level</p>
                    <span className="inline-block mt-0.5 px-2 py-0.5 rounded-full text-xs font-medium bg-gray-100 text-gray-600">
                      Pending analysis
                    </span>
                  </div>
                  <div>
                    <p className="text-xs text-gray-500">Monthly installment</p>
                    <p className="text-sm font-semibold text-gray-900 mt-0.5">{fmt(loan.monthlyInstallment)}</p>
                  </div>
                </div>

                {/* Right: Actions */}
                <div className="flex items-center gap-2 flex-shrink-0">
                  <button
                    onClick={() => openApprove(loan)}
                    className="px-4 py-2 bg-green-600 text-white text-sm rounded-lg hover:bg-green-700 font-medium transition"
                  >
                    Approve
                  </button>
                  <button
                    onClick={() => openReject(loan)}
                    className="px-4 py-2 bg-red-50 text-red-700 border border-red-200 text-sm rounded-lg hover:bg-red-100 font-medium transition"
                  >
                    Reject
                  </button>
                </div>
              </div>

              {/* Affordability quick-view bar */}
              <div className="border-t border-gray-100 bg-gray-50 px-5 py-2.5 flex items-center gap-6 text-xs text-gray-500">
                <span>Loan ID: <code className="font-mono text-gray-700">{loan.id.slice(0, 8)}…</code></span>
                <button className="text-blue-600 hover:underline">View bank statements</button>
                <button className="text-blue-600 hover:underline">View affordability report</button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Decision Modal */}
      {modal && (
        <div className="fixed inset-0 bg-black/40 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl shadow-xl w-full max-w-md p-6">
            <h2 className="text-lg font-semibold text-gray-900 mb-1">
              {modal.action === 'approve' ? 'Approve Loan' : 'Reject Loan Application'}
            </h2>
            <p className="text-sm text-gray-500 mb-5">
              {modal.loan.userFullName} — Requested {fmt(modal.loan.requestedAmount)}
            </p>

            {modal.action === 'approve' ? (
              <div className="space-y-4">
                <div>
                  <label className="block text-xs font-medium text-gray-700 mb-1">Approved amount (ZAR)</label>
                  <input
                    type="number"
                    value={approvedAmount}
                    onChange={e => setApprovedAmount(e.target.value)}
                    className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-gray-700 mb-1">Admin notes (optional)</label>
                  <textarea
                    value={adminNotes}
                    onChange={e => setAdminNotes(e.target.value)}
                    className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm resize-none"
                    rows={3}
                    placeholder="Internal notes…"
                  />
                </div>
              </div>
            ) : (
              <div>
                <label className="block text-xs font-medium text-gray-700 mb-1">Rejection reason (required)</label>
                <textarea
                  value={rejectionReason}
                  onChange={e => setRejectionReason(e.target.value)}
                  className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm resize-none"
                  rows={3}
                  placeholder="State the reason for rejection…"
                />
              </div>
            )}

            <div className="flex gap-3 mt-6">
              <button
                onClick={() => setModal(null)}
                className="flex-1 py-2 border border-gray-200 text-gray-700 text-sm rounded-lg hover:bg-gray-50"
              >
                Cancel
              </button>
              <button
                onClick={handleDecision}
                disabled={processing || (modal.action === 'reject' && !rejectionReason.trim())}
                className={`flex-1 py-2 text-sm rounded-lg font-medium transition disabled:opacity-40
                  ${modal.action === 'approve'
                    ? 'bg-green-600 text-white hover:bg-green-700'
                    : 'bg-red-600 text-white hover:bg-red-700'}`}
              >
                {processing ? 'Processing...' : modal.action === 'approve' ? 'Confirm Approval' : 'Confirm Rejection'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Toast */}
      {toast && (
        <div className="fixed bottom-6 right-6 bg-gray-900 text-white text-sm px-4 py-2.5 rounded-xl shadow-lg z-50">
          {toast}
        </div>
      )}
    </div>
  );
};

export default AdminReview;
