// src/pages/AffordabilityReport.tsx
import React, { useEffect, useState } from 'react';
import { AffordabilityProfile, RiskScore } from '../types';
import { affordabilityService } from '../api/services/index';

const fmt = (n?: number | null) =>
  n != null ? `R ${n.toLocaleString('en-ZA', { minimumFractionDigits: 2 })}` : '—';

const pct = (part?: number | null, whole?: number | null) =>
  part && whole && whole > 0 ? Math.round((part / whole) * 100) : 0;

const RISK_CONFIG = {
  LOW_RISK:    { label: 'Low Risk',    bg: 'bg-green-100',  text: 'text-green-800',  bar: 'bg-green-500' },
  MEDIUM_RISK: { label: 'Medium Risk', bg: 'bg-yellow-100', text: 'text-yellow-800', bar: 'bg-yellow-500' },
  HIGH_RISK:   { label: 'High Risk',   bg: 'bg-red-100',    text: 'text-red-800',    bar: 'bg-red-500' },
};

const MetricCard: React.FC<{ label: string; value: string; sub?: string; highlight?: boolean }> = ({
  label, value, sub, highlight
}) => (
  <div className={`rounded-xl p-4 border ${highlight ? 'bg-blue-50 border-blue-200' : 'bg-white border-gray-200'}`}>
    <p className="text-xs text-gray-500 mb-1">{label}</p>
    <p className={`text-xl font-semibold ${highlight ? 'text-blue-800' : 'text-gray-900'}`}>{value}</p>
    {sub && <p className="text-xs text-gray-400 mt-0.5">{sub}</p>}
  </div>
);

const ScoreBar: React.FC<{ label: string; value: number; max: number; color: string }> = ({
  label, value, max, color
}) => (
  <div className="flex items-center gap-3">
    <span className="text-xs text-gray-500 w-32 flex-shrink-0">{label}</span>
    <div className="flex-1 h-2 bg-gray-100 rounded-full overflow-hidden">
      <div className={`h-full rounded-full ${color}`} style={{ width: `${(value / max) * 100}%` }} />
    </div>
    <span className="text-xs font-medium text-gray-700 w-8 text-right">{value}</span>
  </div>
);

const AffordabilityReport: React.FC = () => {
  const [profile, setProfile] = useState<AffordabilityProfile | null>(null);
  const [risk, setRisk] = useState<RiskScore | null>(null);
  const [loading, setLoading] = useState(true);
  const [analyzing, setAnalyzing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [p, r] = await Promise.all([
        affordabilityService.getProfile(),
        affordabilityService.getRiskScore(),
      ]);
      setProfile(p);
      setRisk(r);
    } catch {
      // no profile yet
    } finally {
      setLoading(false);
    }
  };

  const runAnalysis = async () => {
    setAnalyzing(true);
    setError(null);
    try {
      const [p, r] = await Promise.all([
        affordabilityService.analyze(),
        affordabilityService.getRiskScore(),
      ]);
      setProfile(p);
      setRisk(r);
    } catch (e: any) {
      setError(e?.response?.data?.message || 'Analysis failed. Ensure bank statements are uploaded.');
    } finally {
      setAnalyzing(false);
    }
  };

  useEffect(() => { loadData(); }, []);

  const riskCfg = risk ? RISK_CONFIG[risk.riskLevel] ?? RISK_CONFIG.MEDIUM_RISK : null;

  if (loading) {
    return (
      <div className="flex items-center justify-center py-24 text-gray-400 text-sm">
        <div className="w-5 h-5 border-2 border-blue-500 border-t-transparent rounded-full animate-spin mr-3" />
        Loading affordability profile...
      </div>
    );
  }

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-gray-900">Affordability Report</h1>
          <p className="text-sm text-gray-500 mt-1">
            Based on {profile?.monthsAnalyzed ?? 0} months of bank statement analysis
          </p>
        </div>
        <button
          onClick={runAnalysis}
          disabled={analyzing}
          className="px-4 py-2 bg-blue-700 text-white rounded-lg text-sm font-medium hover:bg-blue-800 disabled:opacity-50 transition"
        >
          {analyzing ? 'Analyzing...' : '↻ Re-analyze'}
        </button>
      </div>

      {error && (
        <div className="p-4 bg-amber-50 border border-amber-200 rounded-xl text-sm text-amber-800">
          {error}
        </div>
      )}

      {!profile ? (
        <div className="bg-white border border-gray-200 rounded-xl p-12 text-center">
          <div className="w-12 h-12 bg-gray-100 rounded-full flex items-center justify-center mx-auto mb-4">
            <svg className="w-6 h-6 text-gray-400" fill="none" viewBox="0 0 24 24" stroke="currentColor">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2}
                d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z" />
            </svg>
          </div>
          <p className="text-gray-500 text-sm mb-4">No affordability profile yet.</p>
          <p className="text-gray-400 text-xs mb-6">Upload bank statements first, then run an analysis.</p>
          <button onClick={runAnalysis} disabled={analyzing}
            className="px-5 py-2 bg-blue-700 text-white rounded-lg text-sm font-medium hover:bg-blue-800 disabled:opacity-50">
            {analyzing ? 'Analyzing...' : 'Run Affordability Analysis'}
          </button>
        </div>
      ) : (
        <>
          {/* Eligibility banner */}
          <div className={`rounded-xl p-5 border flex items-start gap-4
            ${profile.eligible ? 'bg-green-50 border-green-200' : 'bg-red-50 border-red-200'}`}>
            <div className={`w-10 h-10 rounded-full flex items-center justify-center flex-shrink-0
              ${profile.eligible ? 'bg-green-600' : 'bg-red-600'}`}>
              {profile.eligible ? (
                <svg className="w-5 h-5 text-white" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 13l4 4L19 7" />
                </svg>
              ) : (
                <svg className="w-5 h-5 text-white" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
                </svg>
              )}
            </div>
            <div>
              <p className={`font-semibold text-sm ${profile.eligible ? 'text-green-800' : 'text-red-800'}`}>
                {profile.eligible
                  ? `Eligible — you can borrow up to ${fmt(profile.maxLoanAmount)}`
                  : 'Currently not eligible for a loan'}
              </p>
              <p className={`text-xs mt-1 ${profile.eligible ? 'text-green-600' : 'text-red-600'}`}>
                {profile.eligible
                  ? `Max monthly repayment: ${fmt(profile.maxRepaymentAmount)} (30% of disposable income)`
                  : profile.rejectionReason}
              </p>
              <p className="text-xs text-gray-400 mt-1">
                Last analyzed: {new Date(profile.calculatedAt).toLocaleDateString('en-ZA', {
                  day: 'numeric', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit'
                })}
              </p>
            </div>
          </div>

          {/* Key metrics */}
          <div className="grid grid-cols-4 gap-4">
            <MetricCard label="Avg monthly income"   value={fmt(profile.avgMonthlyIncome)}  sub="From salary deposits" />
            <MetricCard label="Avg monthly expenses" value={fmt(profile.avgMonthlyExpenses)} sub="All outgoing payments" />
            <MetricCard label="Disposable income"    value={fmt(profile.disposableIncome)}   sub="Income minus expenses" highlight />
            <MetricCard label="Max repayment"        value={fmt(profile.maxRepaymentAmount)} sub="30% of disposable" highlight />
          </div>

          <div className="grid grid-cols-2 gap-6">
            {/* Income vs Expenses visual */}
            <div className="bg-white border border-gray-200 rounded-xl p-5">
              <h2 className="text-sm font-semibold text-gray-900 mb-4">Income & expense breakdown</h2>
              <div className="space-y-4">
                {[
                  { label: 'Monthly income', value: profile.avgMonthlyIncome, max: profile.avgMonthlyIncome, color: 'bg-blue-500' },
                  { label: 'Monthly expenses', value: profile.avgMonthlyExpenses, max: profile.avgMonthlyIncome, color: 'bg-red-400' },
                  { label: 'Disposable income', value: Math.max(0, profile.disposableIncome), max: profile.avgMonthlyIncome, color: 'bg-green-500' },
                  { label: 'Max repayment (30%)', value: profile.maxRepaymentAmount, max: profile.avgMonthlyIncome, color: 'bg-indigo-400' },
                ].map(item => (
                  <div key={item.label}>
                    <div className="flex justify-between text-xs text-gray-500 mb-1">
                      <span>{item.label}</span>
                      <span className="font-medium text-gray-700">{fmt(item.value)}</span>
                    </div>
                    <div className="h-2.5 bg-gray-100 rounded-full overflow-hidden">
                      <div
                        className={`h-full rounded-full ${item.color}`}
                        style={{ width: `${Math.min(100, pct(item.value, item.max))}%` }}
                      />
                    </div>
                  </div>
                ))}
              </div>

              <div className="mt-4 pt-4 border-t border-gray-100">
                <div className="flex justify-between text-xs">
                  <span className="text-gray-500">Expense-to-income ratio</span>
                  <span className={`font-semibold ${
                    pct(profile.avgMonthlyExpenses, profile.avgMonthlyIncome) > 80
                      ? 'text-red-600' : 'text-gray-800'
                  }`}>
                    {pct(profile.avgMonthlyExpenses, profile.avgMonthlyIncome)}%
                  </span>
                </div>
                <div className="flex justify-between text-xs mt-2">
                  <span className="text-gray-500">Overdraft incidents</span>
                  <span className={`font-semibold ${profile.overdraftCount > 2 ? 'text-red-600' : 'text-green-700'}`}>
                    {profile.overdraftCount}
                  </span>
                </div>
                <div className="flex justify-between text-xs mt-2">
                  <span className="text-gray-500">Income stability score</span>
                  <span className="font-semibold text-gray-800">{profile.incomeStabilityScore}/100</span>
                </div>
                <div className="flex justify-between text-xs mt-2">
                  <span className="text-gray-500">Months analyzed</span>
                  <span className="font-semibold text-gray-800">{profile.monthsAnalyzed}</span>
                </div>
              </div>
            </div>

            {/* Risk Score */}
            {risk && riskCfg && (
              <div className="bg-white border border-gray-200 rounded-xl p-5">
                <div className="flex items-center justify-between mb-4">
                  <h2 className="text-sm font-semibold text-gray-900">Risk profile</h2>
                  <span className={`px-2.5 py-1 rounded-full text-xs font-semibold ${riskCfg.bg} ${riskCfg.text}`}>
                    {riskCfg.label}
                  </span>
                </div>

                {/* Gauge */}
                <div className="flex justify-center mb-4">
                  <svg viewBox="0 0 180 100" width="180" height="100">
                    <path d="M15 90 A75 75 0 0 1 165 90" fill="none" stroke="#E5E7EB" strokeWidth="14" strokeLinecap="round"/>
                    <path d="M15 90 A75 75 0 0 1 165 90" fill="none"
                      stroke={risk.riskLevel === 'LOW_RISK' ? '#22C55E' : risk.riskLevel === 'MEDIUM_RISK' ? '#F59E0B' : '#EF4444'}
                      strokeWidth="14" strokeLinecap="round"
                      strokeDasharray="235"
                      strokeDashoffset={235 - (risk.score / 100) * 235}
                    />
                    <text x="90" y="82" textAnchor="middle" fontSize="26" fontWeight="600" fill="#111827">
                      {risk.score}
                    </text>
                    <text x="90" y="96" textAnchor="middle" fontSize="10" fill="#6B7280">out of 100</text>
                  </svg>
                </div>

                {/* Score components */}
                <div className="space-y-3">
                  <ScoreBar label="Income stability"  value={risk.incomeStability}  max={25} color="bg-blue-500" />
                  <ScoreBar label="Overdraft control" value={25 - (risk.overdraftPenalty ?? 0)} max={25} color="bg-green-500" />
                  <ScoreBar label="Debt ratio"        value={risk.debtRatioScore}   max={25} color="bg-indigo-500" />
                  <ScoreBar label="Savings behavior"  value={risk.savingsBehavior}  max={25} color="bg-purple-500" />
                </div>

                <div className="mt-4 pt-3 border-t border-gray-100 text-xs text-gray-400">
                  Generated: {new Date(risk.generatedAt).toLocaleDateString('en-ZA')}
                </div>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
};

export default AffordabilityReport;
