// src/pages/Reports.tsx
import React from 'react';

const reports = [
  {
    title: 'Borrower Statement',
    description: 'Full transaction history, loan details, and repayment records for a borrower.',
    icon: '📄',
    endpoint: '/reports/borrower',
    badge: 'PDF',
    badgeColor: 'bg-red-100 text-red-700',
  },
  {
    title: 'Repayment History',
    description: 'Detailed breakdown of all repayments made, pending, and overdue.',
    icon: '📅',
    endpoint: '/reports/repayments',
    badge: 'PDF',
    badgeColor: 'bg-red-100 text-red-700',
  },
  {
    title: 'Affordability Report',
    description: 'Income analysis, expense breakdown, disposable income, and loan eligibility assessment.',
    icon: '📊',
    endpoint: '/reports/affordability',
    badge: 'PDF',
    badgeColor: 'bg-red-100 text-red-700',
  },
  {
    title: 'Loan Portfolio (Admin)',
    description: 'Overview of all active, completed, and defaulted loans in the system.',
    icon: '🏦',
    endpoint: '/reports/portfolio',
    badge: 'CSV',
    badgeColor: 'bg-green-100 text-green-700',
    adminOnly: true,
  },
  {
    title: 'Risk Analysis Report (Admin)',
    description: 'Aggregated risk scores and exposure analysis across all borrowers.',
    icon: '⚠️',
    endpoint: '/reports/risk',
    badge: 'PDF',
    badgeColor: 'bg-red-100 text-red-700',
    adminOnly: true,
  },
];

const Reports: React.FC = () => {
  const handleDownload = (endpoint: string) => {
    // In production, this would trigger an authenticated download from the API
    const token = localStorage.getItem('accessToken');
    window.open(`/api${endpoint}?token=${token}`, '_blank');
  };

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-gray-900">Reports</h1>
        <p className="text-sm text-gray-500 mt-1">Download financial statements and analytics reports.</p>
      </div>

      <div className="grid grid-cols-1 gap-4">
        {reports.map(report => (
          <div key={report.title}
            className="bg-white border border-gray-200 rounded-xl p-5 flex items-center justify-between gap-5">
            <div className="flex items-start gap-4 flex-1">
              <div className="w-10 h-10 bg-gray-100 rounded-xl flex items-center justify-center text-xl flex-shrink-0">
                {report.icon}
              </div>
              <div>
                <div className="flex items-center gap-2 mb-0.5">
                  <h2 className="text-sm font-semibold text-gray-900">{report.title}</h2>
                  <span className={`px-2 py-0.5 rounded text-xs font-medium ${report.badgeColor}`}>
                    {report.badge}
                  </span>
                  {report.adminOnly && (
                    <span className="px-2 py-0.5 rounded text-xs font-medium bg-purple-100 text-purple-700">
                      Admin
                    </span>
                  )}
                </div>
                <p className="text-xs text-gray-500">{report.description}</p>
              </div>
            </div>
            <button
              onClick={() => handleDownload(report.endpoint)}
              className="flex items-center gap-2 px-4 py-2 border border-gray-200 rounded-lg text-sm font-medium
                         text-gray-700 hover:bg-gray-50 hover:border-gray-300 transition flex-shrink-0"
            >
              <svg className="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2}
                  d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-4l-4 4m0 0l-4-4m4 4V4" />
              </svg>
              Download
            </button>
          </div>
        ))}
      </div>

      <div className="bg-blue-50 border border-blue-100 rounded-xl p-5">
        <h3 className="text-sm font-semibold text-blue-900 mb-1">Report generation</h3>
        <p className="text-xs text-blue-700">
          Reports are generated in real-time from live data. PDF exports use Apache PDFBox on the backend.
          Large reports may take a few seconds to generate. All downloads are logged for audit purposes.
        </p>
      </div>
    </div>
  );
};

export default Reports;
