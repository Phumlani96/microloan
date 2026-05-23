// src/pages/RepaymentTracking.tsx
import React, { useEffect, useState } from 'react';
import { Repayment, Loan } from '../types';
import { loanService } from '../api/services/index';

const fmt = (n: number) => `R ${n.toLocaleString('en-ZA', { minimumFractionDigits: 2 })}`;

const STATUS_CONFIG: Record<string, { bg: string; text: string; dot: string }> = {
  PAID:    { bg: 'bg-green-100',  text: 'text-green-800',  dot: 'bg-green-500' },
  PENDING: { bg: 'bg-blue-100',   text: 'text-blue-800',   dot: 'bg-blue-400' },
  FAILED:  { bg: 'bg-red-100',    text: 'text-red-800',    dot: 'bg-red-500' },
  OVERDUE: { bg: 'bg-orange-100', text: 'text-orange-800', dot: 'bg-orange-500' },
  PARTIAL: { bg: 'bg-yellow-100', text: 'text-yellow-800', dot: 'bg-yellow-500' },
};

const RepaymentTracking: React.FC = () => {
  const [loans, setLoans] = useState<Loan[]>([]);
  const [selectedLoan, setSelectedLoan] = useState<Loan | null>(null);
  const [schedule, setSchedule] = useState<Repayment[]>([]);
  const [loading, setLoading] = useState(true);
  const [scheduleLoading, setScheduleLoading] = useState(false);

  useEffect(() => {
    loanService.getMyLoans()
      .then(data => {
        const active = data.filter(l => ['ACTIVE', 'APPROVED'].includes(l.status));
        setLoans(active);
        if (active.length > 0) loadSchedule(active[0]);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  const loadSchedule = async (loan: Loan) => {
    setSelectedLoan(loan);
    setScheduleLoading(true);
    try {
      const data = await loanService.getSchedule(loan.id);
      setSchedule(data);
    } catch {
      setSchedule([]);
    } finally {
      setScheduleLoading(false);
    }
  };

  const paid = schedule.filter(r => r.status === 'PAID').length;
  const totalAmt = schedule.reduce((s, r) => s + r.totalAmount, 0);
  const paidAmt = schedule.reduce((s, r) => s + r.paidAmount, 0);

  const getDaysUntilDue = (dateStr: string) => {
    const days = Math.ceil((new Date(dateStr).getTime() - Date.now()) / (1000 * 60 * 60 * 24));
    if (days < 0) return `${Math.abs(days)}d overdue`;
    if (days === 0) return 'Due today';
    return `${days}d remaining`;
  };

  if (loading) return (
    <div className="flex items-center justify-center py-24 text-gray-400 text-sm">
      <div className="w-5 h-5 border-2 border-blue-500 border-t-transparent rounded-full animate-spin mr-3" />
      Loading repayments...
    </div>
  );

  return (
    <div className="max-w-5xl mx-auto space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-gray-900">Repayment Tracking</h1>
        <p className="text-sm text-gray-500 mt-1">Monitor all scheduled and completed repayments.</p>
      </div>

      {loans.length === 0 ? (
        <div className="bg-white border border-gray-200 rounded-xl p-12 text-center">
          <p className="text-gray-400 text-sm">No active loans to track.</p>
        </div>
      ) : (
        <>
          {/* Loan selector tabs */}
          {loans.length > 1 && (
            <div className="flex gap-2">
              {loans.map(loan => (
                <button key={loan.id} onClick={() => loadSchedule(loan)}
                  className={`px-4 py-2 rounded-lg text-sm font-medium border transition
                    ${selectedLoan?.id === loan.id
                      ? 'bg-blue-700 text-white border-blue-700'
                      : 'bg-white text-gray-700 border-gray-200 hover:bg-gray-50'}`}>
                  {loan.purpose} · {fmt(loan.approvedAmount ?? loan.requestedAmount)}
                </button>
              ))}
            </div>
          )}

          {/* Summary cards */}
          {selectedLoan && (
            <div className="grid grid-cols-4 gap-4">
              {[
                { label: 'Approved amount', value: fmt(selectedLoan.approvedAmount ?? 0) },
                { label: 'Outstanding balance', value: fmt(selectedLoan.outstandingBalance ?? 0) },
                { label: 'Total repaid', value: fmt(paidAmt) },
                { label: 'Installments paid', value: `${paid} / ${schedule.length}` },
              ].map(c => (
                <div key={c.label} className="bg-white border border-gray-200 rounded-xl p-4">
                  <p className="text-xs text-gray-500 mb-1">{c.label}</p>
                  <p className="text-lg font-semibold text-gray-900">{c.value}</p>
                </div>
              ))}
            </div>
          )}

          {/* Progress bar */}
          {totalAmt > 0 && (
            <div className="bg-white border border-gray-200 rounded-xl p-5">
              <div className="flex justify-between text-xs text-gray-500 mb-2">
                <span>Repayment progress</span>
                <span>{Math.round((paidAmt / totalAmt) * 100)}% complete</span>
              </div>
              <div className="h-3 bg-gray-100 rounded-full overflow-hidden">
                <div className="h-full bg-blue-600 rounded-full transition-all"
                  style={{ width: `${(paidAmt / totalAmt) * 100}%` }} />
              </div>
              <div className="flex justify-between text-xs text-gray-400 mt-1">
                <span>Paid: {fmt(paidAmt)}</span>
                <span>Total: {fmt(totalAmt)}</span>
              </div>
            </div>
          )}

          {/* Schedule table */}
          <div className="bg-white border border-gray-200 rounded-xl overflow-hidden">
            <div className="px-5 py-4 border-b border-gray-100">
              <h2 className="text-sm font-semibold text-gray-900">
                Repayment schedule — {selectedLoan?.purpose}
              </h2>
            </div>
            {scheduleLoading ? (
              <div className="py-8 text-center text-gray-400 text-sm">Loading schedule...</div>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-sm">
                  <thead className="bg-gray-50">
                    <tr>
                      {['#', 'Due date', 'Principal', 'Interest', 'Total', 'Paid', 'Status', 'Timing'].map(h => (
                        <th key={h} className="text-left px-4 py-3 text-xs font-medium text-gray-500 uppercase tracking-wider">
                          {h}
                        </th>
                      ))}
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-50">
                    {schedule.map(r => {
                      const cfg = STATUS_CONFIG[r.status] ?? STATUS_CONFIG.PENDING;
                      const isUpcoming = r.status === 'PENDING';
                      return (
                        <tr key={r.id} className={`hover:bg-gray-50 ${
                          r.status === 'OVERDUE' ? 'bg-red-50/30' :
                          r.status === 'FAILED' ? 'bg-red-50/30' : ''
                        }`}>
                          <td className="px-4 py-3 text-gray-600 font-medium">{r.installmentNumber}</td>
                          <td className="px-4 py-3 text-gray-700">
                            {new Date(r.dueDate).toLocaleDateString('en-ZA', {
                              day: 'numeric', month: 'short', year: 'numeric'
                            })}
                          </td>
                          <td className="px-4 py-3 text-gray-700">{fmt(r.principalComponent)}</td>
                          <td className="px-4 py-3 text-amber-700">{fmt(r.interestComponent)}</td>
                          <td className="px-4 py-3 font-semibold text-gray-900">{fmt(r.totalAmount)}</td>
                          <td className="px-4 py-3 text-gray-600">
                            {r.paidAmount > 0 ? fmt(r.paidAmount) : '—'}
                          </td>
                          <td className="px-4 py-3">
                            <div className="flex items-center gap-1.5">
                              <div className={`w-1.5 h-1.5 rounded-full ${cfg.dot}`} />
                              <span className={`px-2 py-0.5 rounded-full text-xs font-medium ${cfg.bg} ${cfg.text}`}>
                                {r.status}
                              </span>
                            </div>
                          </td>
                          <td className="px-4 py-3 text-xs">
                            {r.status === 'PAID' ? (
                              <span className="text-green-600">
                                {r.paidAt ? new Date(r.paidAt).toLocaleDateString('en-ZA', { day: 'numeric', month: 'short' }) : 'Paid'}
                              </span>
                            ) : isUpcoming ? (
                              <span className={`${
                                getDaysUntilDue(r.dueDate).includes('overdue') ? 'text-red-600 font-medium' :
                                getDaysUntilDue(r.dueDate).includes('today') ? 'text-orange-600 font-medium' :
                                'text-gray-400'
                              }`}>
                                {getDaysUntilDue(r.dueDate)}
                              </span>
                            ) : (
                              <span className="text-red-500">Retry #{r.retryCount}</span>
                            )}
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
};

export default RepaymentTracking;
