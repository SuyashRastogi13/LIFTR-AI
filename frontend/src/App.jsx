import { lazy, Suspense } from 'react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { LoadingSpinner } from './components/ui'
import { AuthProvider } from './context/AuthContext'
import { ThemeProvider } from './context/ThemeContext'
import AppLayout from './layouts/AppLayout'
import VisitTracker from './components/VisitTracker'

// lazy(): each page is downloaded only when first visited, so the first load is smaller.
const Coach = lazy(() => import('./pages/Coach'))
const Dashboard = lazy(() => import('./pages/Dashboard'))
const Hydration = lazy(() => import('./pages/Hydration'))
const Landing = lazy(() => import('./pages/Landing'))
const Login = lazy(() => import('./pages/Login'))
const ForgotPassword = lazy(() => import('./pages/ForgotPassword'))
const ResetPassword = lazy(() => import('./pages/ResetPassword'))
const Meals = lazy(() => import('./pages/Meals'))
const Admin = lazy(() => import('./pages/Admin'))
const Achievements = lazy(() => import('./pages/Achievements'))
const Privacy = lazy(() => import('./pages/Privacy'))
const Terms = lazy(() => import('./pages/Terms'))
const Unsubscribe = lazy(() => import('./pages/Unsubscribe'))
const Suggestions = lazy(() => import('./pages/Suggestions'))
const SharedProgress = lazy(() => import('./pages/SharedProgress'))
const Support = lazy(() => import('./pages/Support'))
const Nutrition = lazy(() => import('./pages/Nutrition'))
const Onboarding = lazy(() => import('./pages/Onboarding'))
const Plans = lazy(() => import('./pages/Plans'))
const Progress = lazy(() => import('./pages/Progress'))
const Register = lazy(() => import('./pages/Register'))
const Settings = lazy(() => import('./pages/Settings'))
const Workouts = lazy(() => import('./pages/Workouts'))

export default function App() {
  return (
    <ThemeProvider>
    <AuthProvider>
      <BrowserRouter>
        <VisitTracker />
        <Suspense fallback={<LoadingSpinner className="min-h-screen" />}>
        <Routes>
          {/* Public pages */}
          <Route path="/" element={<Landing />} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/forgot-password" element={<ForgotPassword />} />
          <Route path="/reset-password" element={<ResetPassword />} />
          <Route path="/privacy" element={<Privacy />} />
          <Route path="/terms" element={<Terms />} />
          <Route path="/unsubscribe" element={<Unsubscribe />} />
          <Route path="/s/:slug" element={<SharedProgress />} />
          <Route path="/support" element={<Support />} />
          <Route path="/onboarding" element={<Onboarding />} />

          {/* Logged-in pages: AppLayout checks the login and draws the sidebar */}
          <Route element={<AppLayout />}>
            <Route path="/dashboard" element={<Dashboard />} />
            <Route path="/nutrition" element={<Nutrition />} />
            <Route path="/workouts" element={<Workouts />} />
            <Route path="/plans" element={<Plans />} />
            <Route path="/hydration" element={<Hydration />} />
            <Route path="/progress" element={<Progress />} />
            <Route path="/coach" element={<Coach />} />
            <Route path="/settings" element={<Settings />} />
            <Route path="/meals" element={<Meals />} />
            <Route path="/admin" element={<Admin />} />
            <Route path="/achievements" element={<Achievements />} />
            <Route path="/suggestions" element={<Suggestions />} />
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
        </Suspense>
      </BrowserRouter>
    </AuthProvider>
    </ThemeProvider>
  )
}
