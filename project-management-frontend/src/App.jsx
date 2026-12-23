import { lazy, Suspense } from 'react'
import { CssBaseline, ThemeProvider, createTheme } from '@mui/material'
import { Box, CircularProgress, Typography } from '@mui/material'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './context/AuthContext'
import { useAuth } from './context/auth'
import MainLayout from './layouts/MainLayout'
import ErrorBoundary from './components/ErrorBoundary'
import ProtectedRoute from './routes/ProtectedRoute'
import './App.css'

const DashboardPage = lazy(() => import('./pages/DashboardPage'))
const DepartmentsPage = lazy(() => import('./pages/DepartmentsPage'))
const DailyUpdatesPage = lazy(() => import('./pages/DailyUpdatesPage'))
const LoginPage = lazy(() => import('./pages/LoginPage'))
const NotificationsPage = lazy(() => import('./pages/NotificationsPage'))
const ProjectsPage = lazy(() => import('./pages/ProjectsPage'))
const TasksPage = lazy(() => import('./pages/TasksPage'))
const UsersPage = lazy(() => import('./pages/UsersPage'))
const ActivityLogPage = lazy(() => import('./pages/ActivityLogPage'))

const theme = createTheme({
  palette: {
    primary: { main: '#1E3A8A', dark: '#0F172A' },
    secondary: { main: '#3B82F6' },
    background: { default: '#F8FAFC', paper: '#FFFFFF' },
    success: { main: '#16A34A' },
    warning: { main: '#F59E0B' },
    error: { main: '#DC2626' },
  },
  shape: { borderRadius: 12 },
  typography: {
    fontFamily: '"Inter", "Segoe UI", Arial, sans-serif',
    h4: { fontWeight: 700 },
    h5: { fontWeight: 700 },
    h6: { fontWeight: 700 },
    button: { textTransform: 'none', fontWeight: 600 },
  },
})

function HomeRedirect() {
  const { user, loading } = useAuth()
  if (loading) return null
  return <Navigate to={user ? '/dashboard' : '/login'} replace />
}

function PageLoadingFallback() {
  return (
    <Box role="status" aria-label="Loading page" sx={{ minHeight: '50vh', display: 'grid', placeItems: 'center' }}>
      <Box sx={{ display: 'grid', justifyItems: 'center', gap: 1 }}>
        <CircularProgress size={32} />
        <Typography variant="body2" color="text.secondary">Loading page…</Typography>
      </Box>
    </Box>
  )
}

function App() {
  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <BrowserRouter>
        <AuthProvider>
          <Suspense fallback={<PageLoadingFallback />}>
            <Routes>
              <Route path="/login" element={<LoginPage />} />
              <Route element={<ProtectedRoute />}>
                <Route element={<MainLayout />}>
                  <Route path="/dashboard" element={<DashboardPage />} />
                  <Route
                    path="/departments"
                    element={
                      <ProtectedRoute roles={['SUPER_ADMIN', 'ADMIN']}>
                        <DepartmentsPage />
                      </ProtectedRoute>
                    }
                  />
                  <Route
                    path="/users"
                    element={
                      <ProtectedRoute roles={['SUPER_ADMIN', 'ADMIN']}>
                        <UsersPage />
                      </ProtectedRoute>
                    }
                  />
                  <Route path="/projects" element={<ProjectsPage />} />
                  <Route path="/tasks" element={<TasksPage />} />
                  <Route path="/daily-updates" element={<DailyUpdatesPage />} />
                  <Route path="/activity-logs" element={<ActivityLogPage />} />
                  <Route
                    path="/notifications"
                    element={(
                      <ErrorBoundary>
                        <NotificationsPage />
                      </ErrorBoundary>
                    )}
                  />
                </Route>
              </Route>
              <Route path="/" element={<HomeRedirect />} />
              <Route path="*" element={<HomeRedirect />} />
            </Routes>
          </Suspense>
        </AuthProvider>
      </BrowserRouter>
    </ThemeProvider>
  )
}

export default App
