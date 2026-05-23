// src/App.tsx
import React, { Suspense, lazy } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import AppLayout from './components/layout/AppLayout';

// Lazy-load pages for code splitting
const Login             = lazy(() => import('./pages/Login'));
const Register          = lazy(() => import('./pages/Register'));
const Dashboard         = lazy(() => import('./pages/Dashboard'));
const BankStatementUpload = lazy(() => import('./pages/BankStatementUpload'));
const AffordabilityReport = lazy(() => import('./pages/AffordabilityReport'));
const LoanApplication   = lazy(() => import('./pages/LoanApplication'));
const LoanDetails       = lazy(() => import('./pages/LoanDetails'));
const WalletLedger      = lazy(() => import('./pages/WalletLedger'));
const RepaymentTracking = lazy(() => import('./pages/RepaymentTracking'));
const AdminReview       = lazy(() => import('./pages/admin/AdminReview'));
const Reports           = lazy(() => import('./pages/Reports'));

const ProtectedRoute: React.FC<{ children: React.ReactNode; adminOnly?: boolean }> = ({
  children, adminOnly = false
}) => {
  const { isAuthenticated, isAdmin, isLoading } = useAuth();
  if (isLoading) return <LoadingScreen />;
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  if (adminOnly && !isAdmin) return <Navigate to="/dashboard" replace />;
  return <>{children}</>;
};

const LoadingScreen: React.FC = () => (
  <div className="min-h-screen flex items-center justify-center bg-gray-50">
    <div className="flex items-center gap-3 text-gray-500 text-sm">
      <div className="w-5 h-5 border-2 border-blue-600 border-t-transparent rounded-full animate-spin" />
      Loading...
    </div>
  </div>
);

const App: React.FC = () => (
  <AuthProvider>
    <BrowserRouter>
      <Suspense fallback={<LoadingScreen />}>
        <Routes>
          {/* Public routes */}
          <Route path="/login"    element={<Login />} />
          <Route path="/register" element={<Register />} />

          {/* Protected routes */}
          <Route path="/" element={
            <ProtectedRoute>
              <AppLayout />
            </ProtectedRoute>
          }>
            <Route index element={<Navigate to="/dashboard" replace />} />
            <Route path="dashboard"     element={<Dashboard />} />
            <Route path="apply"         element={<LoanApplication />} />
            <Route path="loans"         element={<LoanDetails />} />
            <Route path="statements"    element={<BankStatementUpload />} />
            <Route path="affordability" element={<AffordabilityReport />} />
            <Route path="wallet"        element={<WalletLedger />} />
            <Route path="repayments"    element={<RepaymentTracking />} />
            <Route path="reports"       element={<Reports />} />

            {/* Admin-only */}
            <Route path="admin/review" element={
              <ProtectedRoute adminOnly>
                <AdminReview />
              </ProtectedRoute>
            } />
          </Route>

          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Routes>
      </Suspense>
    </BrowserRouter>
  </AuthProvider>
);

export default App;
