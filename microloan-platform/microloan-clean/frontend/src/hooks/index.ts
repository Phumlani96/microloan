// src/hooks/useLoanCalculator.ts
import { useMemo } from 'react';

interface LoanCalculation {
  monthlyInstallment: number;
  totalRepayable: number;
  totalInterest: number;
  effectiveMonthlyRate: number;
  schedule: InstallmentRow[];
}

interface InstallmentRow {
  month: number;
  principal: number;
  interest: number;
  total: number;
  balance: number;
}

export function useLoanCalculator(
  principal: number,
  annualRate: number,
  termMonths: number
): LoanCalculation {
  return useMemo(() => {
    if (!principal || !annualRate || !termMonths) {
      return {
        monthlyInstallment: 0,
        totalRepayable: 0,
        totalInterest: 0,
        effectiveMonthlyRate: 0,
        schedule: [],
      };
    }

    const r = annualRate / 12;
    const pmt = principal * (r * Math.pow(1 + r, termMonths)) / (Math.pow(1 + r, termMonths) - 1);
    const total = pmt * termMonths;

    // Generate amortisation schedule
    const schedule: InstallmentRow[] = [];
    let balance = principal;

    for (let i = 1; i <= termMonths; i++) {
      const interest = balance * r;
      const principalPart = i === termMonths ? balance : pmt - interest;
      balance = Math.max(0, balance - principalPart);
      schedule.push({
        month: i,
        principal: Math.round(principalPart * 100) / 100,
        interest: Math.round(interest * 100) / 100,
        total: Math.round(pmt * 100) / 100,
        balance: Math.round(balance * 100) / 100,
      });
    }

    return {
      monthlyInstallment: Math.round(pmt * 100) / 100,
      totalRepayable: Math.round(total * 100) / 100,
      totalInterest: Math.round((total - principal) * 100) / 100,
      effectiveMonthlyRate: r,
      schedule,
    };
  }, [principal, annualRate, termMonths]);
}

// src/hooks/useAffordability.ts
import { useState, useCallback } from 'react';
import { AffordabilityProfile, RiskScore } from '../types';
import { affordabilityService } from '../api/services/index';

export function useAffordability() {
  const [profile, setProfile] = useState<AffordabilityProfile | null>(null);
  const [riskScore, setRiskScore] = useState<RiskScore | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const analyze = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [prof, risk] = await Promise.all([
        affordabilityService.analyze(),
        affordabilityService.getRiskScore(),
      ]);
      setProfile(prof);
      setRiskScore(risk);
    } catch (e: any) {
      setError(e?.response?.data?.message || 'Analysis failed');
    } finally {
      setLoading(false);
    }
  }, []);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [prof, risk] = await Promise.all([
        affordabilityService.getProfile(),
        affordabilityService.getRiskScore(),
      ]);
      setProfile(prof);
      setRiskScore(risk);
    } catch {
      // Profile might not exist yet — that's OK
    } finally {
      setLoading(false);
    }
  }, []);

  return { profile, riskScore, loading, error, analyze, load };
}
