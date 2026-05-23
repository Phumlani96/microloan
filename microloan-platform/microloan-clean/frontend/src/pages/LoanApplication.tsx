// src/pages/LoanApplication.tsx
import React, { useState, useEffect } from 'react';
import { useLoanCalculator } from '../hooks/index';
import { loanService } from '../api/services/index';
import { AffordabilityProfile } from '../types';
import { affordabilityService } from '../api/services/index';

const PURPOSES = [
  'Business expansion',
  'Equipment purchase',
  'Working capital',
  'Inventory',
  'Marketing',
  'Emergency',
  'Debt consolidation',
  'Home improvement',
  'Education',
  'Other',
];

const TERMS = [3, 6, 12, 18, 24, 36];

const fmt = (n: number) => `R ${n.toLocaleString('en-ZA', { minimumFractionDigits: 2 })}`;

const LoanApplication: React.FC = () => {
  const [amount, setAmount] = useState(10000);
  const [term, setTerm] = useState(12);
  const [purpose, setPurpose] = useState('Business expansion');
  const [profile, setProfile] = useState<AffordabilityProfile | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [loadingProfile, setLoadingProfile] = useState(true);

  const calc = useLoanCalculator(amount, 0.18, term);

  useEffect(() => {
    affordabilityService.getProfile()
      .then(setProfile)
      .catch(() => {}) // profile may not exist yet
      .finally(() => setLoadingProfile(false));
  }, []);

  const maxAmount = profile?.maxLoanAmount ?? 0;
  const maxRepayment = profile?.maxRepaymentAmount ?? 0;
  const exceedsRepayment = calc.monthlyInstallment > maxRepayment;
  const exceedsLimit = amount > maxAmount;
  const canSubmit = profile?.eligible && !exceedsLimit && !exceedsRepayment;

  const handleSubmit = async () => {
    setError(null);
    setSubmitting(true);
    try {
      await loanService.apply(amount, term, purpose);
      setSubmitted(true);
    } catch (e: any) {
      setError(e?.response?.data?.message || 'Application failed. Please try again.');
    } finally {
      setSubmitting(false);
    }
  };

  if (submitted) {
    return (
      <div className="max-w-lg mx-auto mt-16 text-center">
        <div className="w-16 h-16 bg-green-100 rounded-full flex items-center justify-center mx-auto mb-4">
          <svg className="w-8 h-8 text-green-600" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
          </svg>
        </div>
        <h2 className="text-xl font-semibold text-gray-900 mb-2">Application submitted</h2>
        <p className="text-sm text-gray-500">
          Your loan application is under review. You will receive a notification once a decision is made.
        </p>
        <button
          onClick={() => setSubmitted(false)}
          className="mt-6 px-5 py-2 bg-blue-700 text-white rounded-lg text-sm font-medium hover:bg-blue-800"
        >
          Apply for another loan
        </button>
      </div>
    );
  }

  return (
    <div className="max-w-5xl mx-auto">
      <div className="mb-6">
        <h1 className="text-2xl font-semibold text-gray-900">Apply for a Loan</h1>
        <p className="text-sm text-gray-500 mt-1">
          Your eligible loan amount is calculated from your affordability profile.
        </p>
      </div>

      <div className="grid grid-cols-3 gap-6">
        {/* Left: Form */}
        <div className="col-span-2 space-y-5">

          {/* Eligibility Banner */}
          {!loadingProfile && profile && (
            <div className={`rounded-xl p-4 border flex items-start gap-3
              ${profile.eligible ? 'bg-green-50 border-green-200' : 'bg-red-50 border-red-200'}`}>
              <div className={`w-8 h-8 rounded-full flex items-center justify-center flex-shrink-0
                ${profile.eligible ? 'bg-green-600' : 'bg-red-600'}`}>
                {profile.eligible ? (
                  <svg className="w-4 h-4 text-white" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
                  </svg>
                ) : (
                  <svg className="w-4 h-4 text-white" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                    <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
                  </svg>
                )}
              </div>
              <div>
                <p className={`text-sm font-semibold ${profile.eligible ? 'text-green-800' : 'text-red-800'}`}>
                  {profile.eligible
                    ? `You are eligible to borrow up to ${fmt(maxAmount)}`
                    : 'Not currently eligible for a loan'}
                </p>
                <p className={`text-xs mt-0.5 ${profile.eligible ? 'text-green-600' : 'text-red-600'}`}>
                  {profile.eligible
                    ? `Max monthly repayment: ${fmt(maxRepayment)} · Based on ${profile.monthsAnalyzed} months of data`
                    : profile.rejectionReason}
                </p>
              </div>
            </div>
          )}

          {/* Amount Slider */}
          <div className="bg-white border border-gray-200 rounded-xl p-5">
            <label className="block text-sm font-medium text-gray-700 mb-3">
              Loan amount: <span className="text-blue-700 font-semibold">{fmt(amount)}</span>
            </label>
            <input
              type="range"
              min={500}
              max={Math.min(maxAmount || 100000, 100000)}
              step={500}
              value={amount}
              onChange={e => setAmount(Number(e.target.value))}
              className="w-full accent-blue-700"
            />
            <div className="flex justify-between text-xs text-gray-400 mt-1">
              <span>R 500</span>
              <span>{fmt(Math.min(maxAmount || 100000, 100000))}</span>
            </div>

            <div className="mt-4">
              <label className="block text-xs font-medium text-gray-600 mb-1">Or enter exact amount</label>
              <input
                type="number"
                value={amount}
                onChange={e => setAmount(Number(e.target.value))}
                className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm"
                min={500}
              />
            </div>
          </div>

          {/* Term Selection */}
          <div className="bg-white border border-gray-200 rounded-xl p-5">
            <label className="block text-sm font-medium text-gray-700 mb-3">Repayment term</label>
            <div className="grid grid-cols-6 gap-2">
              {TERMS.map(t => (
                <button
                  key={t}
                  onClick={() => setTerm(t)}
                  className={`py-2 rounded-lg text-sm font-medium border transition
                    ${term === t
                      ? 'bg-blue-700 text-white border-blue-700'
                      : 'bg-gray-50 text-gray-700 border-gray-200 hover:border-blue-400'}`}
                >
                  {t}mo
                </button>
              ))}
            </div>
          </div>

          {/* Purpose */}
          <div className="bg-white border border-gray-200 rounded-xl p-5">
            <label className="block text-sm font-medium text-gray-700 mb-2">Loan purpose</label>
            <select
              value={purpose}
              onChange={e => setPurpose(e.target.value)}
              className="w-full border border-gray-300 rounded-lg px-3 py-2 text-sm"
            >
              {PURPOSES.map(p => <option key={p}>{p}</option>)}
            </select>
          </div>

          {error && (
            <div className="p-4 bg-red-50 border border-red-200 rounded-xl text-sm text-red-700">
              {error}
            </div>
          )}

          <button
            onClick={handleSubmit}
            disabled={!canSubmit || submitting}
            className="w-full py-3 bg-blue-700 text-white rounded-xl font-medium text-sm
                       hover:bg-blue-800 disabled:opacity-40 disabled:cursor-not-allowed transition"
          >
            {submitting ? 'Submitting application...' : 'Submit Loan Application'}
          </button>

          {exceedsRepayment && (
            <p className="text-xs text-amber-700 text-center">
              Monthly installment ({fmt(calc.monthlyInstallment)}) exceeds your repayment capacity ({fmt(maxRepayment)}).
              Reduce the loan amount or extend the term.
            </p>
          )}
        </div>

        {/* Right: Summary */}
        <div className="space-y-4">
          <div className="bg-white border border-gray-200 rounded-xl p-5">
            <h2 className="text-sm font-semibold text-gray-900 mb-4">Loan summary</h2>

            <div className="space-y-3">
              {[
                ['Principal', fmt(amount)],
                ['Interest rate', '18% p.a.'],
                ['Term', `${term} months`],
                ['Monthly installment', fmt(calc.monthlyInstallment)],
                ['Total interest', fmt(calc.totalInterest)],
                ['Total repayable', fmt(calc.totalRepayable)],
              ].map(([label, value]) => (
                <div key={label} className="flex justify-between text-sm">
                  <span className="text-gray-500">{label}</span>
                  <span className="font-medium text-gray-900">{value}</span>
                </div>
              ))}
            </div>

            <div className={`mt-4 pt-3 border-t border-gray-100 text-xs font-medium
              ${exceedsRepayment ? 'text-red-600' : 'text-green-600'}`}>
              {exceedsRepayment
                ? '⚠ Installment exceeds repayment capacity'
                : '✓ Within your repayment capacity'}
            </div>
          </div>

          {/* Amortisation Preview */}
          {calc.schedule.length > 0 && (
            <div className="bg-white border border-gray-200 rounded-xl p-5">
              <h2 className="text-sm font-semibold text-gray-900 mb-3">First 3 installments</h2>
              <table className="w-full text-xs">
                <thead>
                  <tr className="text-gray-400 border-b border-gray-100">
                    <th className="text-left pb-2">#</th>
                    <th className="text-right pb-2">Principal</th>
                    <th className="text-right pb-2">Interest</th>
                    <th className="text-right pb-2">Balance</th>
                  </tr>
                </thead>
                <tbody>
                  {calc.schedule.slice(0, 3).map(row => (
                    <tr key={row.month} className="border-b border-gray-50">
                      <td className="py-1.5 text-gray-600">{row.month}</td>
                      <td className="py-1.5 text-right">R{row.principal.toFixed(0)}</td>
                      <td className="py-1.5 text-right text-amber-600">R{row.interest.toFixed(0)}</td>
                      <td className="py-1.5 text-right font-medium">R{row.balance.toFixed(0)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default LoanApplication;
