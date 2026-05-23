// src/pages/WalletLedger.tsx
import React, { useEffect, useState } from 'react';
import { WalletAccount, LedgerTransaction, Page } from '../types';
import { walletService } from '../api/services/index';

const fmt = (n: number) => `R ${n.toLocaleString('en-ZA', { minimumFractionDigits: 2 })}`;

const TYPE_CONFIG = {
  CREDIT:     { dot: 'bg-green-500',  sign: '+', color: 'text-green-700', label: 'Credit' },
  DEBIT:      { dot: 'bg-red-500',    sign: '−', color: 'text-red-700',   label: 'Debit' },
  ADJUSTMENT: { dot: 'bg-amber-500',  sign: '~', color: 'text-amber-700', label: 'Adjustment' },
  REVERSAL:   { dot: 'bg-gray-500',   sign: '↩', color: 'text-gray-700',  label: 'Reversal' },
};

const WalletLedger: React.FC = () => {
  const [wallet, setWallet] = useState<WalletAccount | null>(null);
  const [ledgerPage, setLedgerPage] = useState<Page<LedgerTransaction> | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState<string>('ALL');

  const load = async (p = 0) => {
    setLoading(true);
    try {
      const [w, l] = await Promise.all([
        walletService.getMyWallet(),
        walletService.getLedger(p, 15),
      ]);
      setWallet(w);
      setLedgerPage(l);
    } catch {/* handle */} finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(page); }, [page]);

  const entries = ledgerPage?.content ?? [];
  const filtered = filter === 'ALL' ? entries : entries.filter(e => e.type === filter);

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <h1 className="text-2xl font-semibold text-gray-900">Wallet & Ledger</h1>

      {/* Wallet card */}
      {wallet && (
        <div className="bg-gradient-to-r from-blue-800 to-blue-900 rounded-2xl p-6 text-white">
          <div className="flex items-start justify-between">
            <div>
              <p className="text-blue-300 text-xs font-medium mb-1">Available balance</p>
              <p className="text-4xl font-bold">{fmt(wallet.balance)}</p>
              <p className="text-blue-300 text-xs mt-2">
                {wallet.accountNumber} · {wallet.currency}
              </p>
            </div>
            <div className="w-12 h-12 bg-white/10 rounded-xl flex items-center justify-center">
              <svg className="w-6 h-6 text-white" viewBox="0 0 24 24" fill="currentColor">
                <path d="M21 18v1c0 1.1-.9 2-2 2H5c-1.11 0-2-.9-2-2V5c0-1.1.89-2 2-2h14c1.1 0 2 .9 2 2v1h-9c-1.11 0-2 .9-2 2v8c0 1.1.89 2 2 2h9zm-9-2h10V8H12v8zm4-2.5c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5z"/>
              </svg>
            </div>
          </div>
          <div className="mt-4 pt-4 border-t border-white/20 flex gap-6">
            <div>
              <p className="text-blue-300 text-xs">Total credited</p>
              <p className="text-white font-semibold text-sm mt-0.5">
                {fmt(entries.filter(e => e.type === 'CREDIT').reduce((s, e) => s + e.amount, 0))}
              </p>
            </div>
            <div>
              <p className="text-blue-300 text-xs">Total debited</p>
              <p className="text-white font-semibold text-sm mt-0.5">
                {fmt(entries.filter(e => e.type === 'DEBIT').reduce((s, e) => s + e.amount, 0))}
              </p>
            </div>
          </div>
        </div>
      )}

      {/* Ledger table */}
      <div className="bg-white border border-gray-200 rounded-xl overflow-hidden">
        <div className="px-5 py-4 border-b border-gray-100 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <h2 className="text-sm font-semibold text-gray-900">Transaction ledger</h2>
            <span className="px-2 py-0.5 bg-gray-100 text-gray-500 text-xs rounded-full font-medium">
              Immutable · Append-only
            </span>
          </div>
          <div className="flex gap-1">
            {['ALL', 'CREDIT', 'DEBIT', 'ADJUSTMENT'].map(f => (
              <button key={f} onClick={() => setFilter(f)}
                className={`px-3 py-1 rounded-lg text-xs font-medium transition
                  ${filter === f ? 'bg-blue-700 text-white' : 'bg-gray-100 text-gray-600 hover:bg-gray-200'}`}>
                {f}
              </button>
            ))}
          </div>
        </div>

        {loading ? (
          <div className="py-12 text-center text-gray-400 text-sm">Loading ledger...</div>
        ) : filtered.length === 0 ? (
          <div className="py-12 text-center text-gray-400 text-sm">No transactions yet.</div>
        ) : (
          <div className="divide-y divide-gray-50">
            {filtered.map(entry => {
              const cfg = TYPE_CONFIG[entry.type] ?? TYPE_CONFIG.CREDIT;
              return (
                <div key={entry.id} className="px-5 py-3.5 flex items-center gap-4 hover:bg-gray-50">
                  <div className={`w-2 h-2 rounded-full flex-shrink-0 ${cfg.dot}`} />
                  <div className="flex-1 min-w-0">
                    <p className="text-sm text-gray-900 font-medium truncate">{entry.description}</p>
                    <p className="text-xs text-gray-400 mt-0.5">
                      {new Date(entry.createdAt).toLocaleDateString('en-ZA', {
                        day: 'numeric', month: 'short', year: 'numeric',
                        hour: '2-digit', minute: '2-digit'
                      })}
                      {entry.referenceType && ` · ${entry.referenceType}`}
                    </p>
                  </div>
                  <div className="text-right flex-shrink-0">
                    <p className={`text-sm font-semibold ${cfg.color}`}>
                      {cfg.sign}{fmt(entry.amount)}
                    </p>
                    <p className="text-xs text-gray-400 mt-0.5">
                      Bal: {fmt(entry.balanceAfter)}
                    </p>
                  </div>
                </div>
              );
            })}
          </div>
        )}

        {/* Pagination */}
        {ledgerPage && ledgerPage.totalPages > 1 && (
          <div className="px-5 py-3 border-t border-gray-100 flex items-center justify-between text-xs text-gray-500">
            <span>Page {page + 1} of {ledgerPage.totalPages} · {ledgerPage.totalElements} entries</span>
            <div className="flex gap-2">
              <button disabled={page === 0} onClick={() => setPage(p => p - 1)}
                className="px-3 py-1 border border-gray-200 rounded-lg disabled:opacity-40 hover:bg-gray-50">
                ← Prev
              </button>
              <button disabled={page >= ledgerPage.totalPages - 1} onClick={() => setPage(p => p + 1)}
                className="px-3 py-1 border border-gray-200 rounded-lg disabled:opacity-40 hover:bg-gray-50">
                Next →
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default WalletLedger;
