import { Eye as Visibility, EyeOff as VisibilityOff } from 'lucide-react'
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  IconButton,
  InputAdornment,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import { useState } from 'react'
import { Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/auth'

export default function LoginPage() {
  const { user, loading: sessionLoading, login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [formError, setFormError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})

  if (sessionLoading) {
    return <Box className="full-page-loader"><CircularProgress /></Box>
  }
  if (user) {
    return <Navigate to="/dashboard" replace />
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    const errors = {}
    if (!email.trim()) errors.email = 'Enter your work email.'
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) errors.email = 'Enter a valid email address.'
    if (!password) errors.password = 'Enter your password.'
    setFieldErrors(errors)
    setFormError('')
    if (Object.keys(errors).length) return

    setSubmitting(true)
    try {
      await login({ email: email.trim(), password })
      const destination = location.state?.from?.pathname || '/dashboard'
      navigate(destination, { replace: true })
    } catch (error) {
      setFormError(error.response?.data?.message || 'Unable to sign in. Check your credentials and try again.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Box className="login-page">
      <Paper elevation={0} className="login-card">
        <Box className="login-brand">
          <Box className="brand-mark">M</Box>
          <Box>
            <Typography fontWeight={800} color="primary.dark">Manasvi</Typography>
            <Typography variant="caption" color="text.secondary">Project Workspace</Typography>
          </Box>
        </Box>

        <Stack spacing={0.75} sx={{ mb: 3.5 }}>
          <Typography variant="h4" component="h1">Welcome back</Typography>
          <Typography color="text.secondary">Sign in to manage your work and team.</Typography>
        </Stack>

        {formError && <Alert severity="error" role="alert" sx={{ mb: 2.5 }}>{formError}</Alert>}

        <Box component="form" onSubmit={handleSubmit} noValidate>
          <Stack spacing={2.25}>
            <TextField
              label="Work email"
              type="email"
              autoComplete="email"
              autoFocus
              fullWidth
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              error={Boolean(fieldErrors.email)}
              helperText={fieldErrors.email}
              slotProps={{ htmlInput: { 'aria-label': 'Work email' } }}
            />
            <TextField
              label="Password"
              type={showPassword ? 'text' : 'password'}
              autoComplete="current-password"
              fullWidth
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              error={Boolean(fieldErrors.password)}
              helperText={fieldErrors.password}
              slotProps={{
                htmlInput: { 'aria-label': 'Password' },
                input: {
                  endAdornment: (
                    <InputAdornment position="end">
                      <IconButton
                        aria-label={showPassword ? 'Hide password' : 'Show password'}
                        onClick={() => setShowPassword((visible) => !visible)}
                        edge="end"
                      >
                        {showPassword ? <VisibilityOff /> : <Visibility />}
                      </IconButton>
                    </InputAdornment>
                  ),
                },
              }}
            />
            <Button type="submit" variant="contained" size="large" fullWidth disabled={submitting} sx={{ mt: 1, py: 1.35 }}>
              {submitting ? <CircularProgress size={22} color="inherit" /> : 'Sign in'}
            </Button>
          </Stack>
        </Box>

        <Typography variant="caption" color="text.secondary" display="block" sx={{ mt: 3.5, textAlign: 'center' }}>
          Secure access for Manasvi Tech Solutions
        </Typography>
      </Paper>
    </Box>
  )
}
