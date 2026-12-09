import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { Lock } from 'lucide-react'
import AuthLayout from '@/components/layout/AuthLayout'
import FormField from '@/components/forms/FormField'
import PasswordInput from '@/components/forms/PasswordInput'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { useAuth } from '@/context/AuthContext'
import useCountdown from '@/hooks/useCountdown'
import { authService } from '@/services/authService'
import { ROUTES } from '@/constants/routes'
import { getApiError, getErrorMessage } from '@/utils/errors'
import { formatCountdown } from '@/utils/time'

export default function Login() {
  const { signIn } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [lockedUntil, setLockedUntil] = useState(0) // ms timestamp from the server's 429 response

  const secondsLeft = useCountdown(lockedUntil)
  const locked = secondsLeft > 0

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (locked || submitting) return
    setError('')
    setSubmitting(true)
    try {
      const data = await authService.login(email.trim(), password)
      signIn(data)
      navigate(location.state?.from?.pathname || ROUTES.DASHBOARD, { replace: true })
    } catch (err) {
      const api = getApiError(err)
      if (api?.error === 'ACCOUNT_LOCKED' && api.lockedUntil) {
        setLockedUntil(Date.parse(api.lockedUntil))
        setPassword('')
      } else if (api?.error === 'EMAIL_NOT_VERIFIED') {
        navigate(ROUTES.VERIFY_EMAIL, { state: { email: email.trim() } })
        return
      } else {
        setError(getErrorMessage(err))
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout
      title="Welcome back"
      description="Log in to manage your money."
      footer={
        <>
          New to MoneyMate?{' '}
          <Link to={ROUTES.REGISTER} className="font-medium text-primary hover:underline">
            Create an account
          </Link>
        </>
      }
    >
      <form onSubmit={handleSubmit} className="space-y-4" noValidate>
        {location.state?.message && <Alert variant="success">{location.state.message}</Alert>}

        {locked && (
          <Alert variant="destructive">
            <div className="flex items-center gap-2 font-medium">
              <Lock className="size-4" /> Too many wrong attempts
            </div>
            <p className="mt-1">
              Try again in <span className="font-mono font-semibold">{formatCountdown(secondsLeft)}</span>. Forgot your password? Reset it to unlock right away.
            </p>
          </Alert>
        )}
        {error && !locked && <Alert variant="destructive">{error}</Alert>}

        <FormField id="email" label="Email">
          <Input id="email" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
        </FormField>
        <FormField id="password" label="Password">
          <PasswordInput id="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} required />
        </FormField>

        <div className="text-right text-sm">
          <Link to={ROUTES.FORGOT_PASSWORD} className="text-primary hover:underline">
            Forgot password?
          </Link>
        </div>

        <Button type="submit" className="w-full" disabled={locked || submitting || !email || !password}>
          {submitting && <Spinner />}
          {locked ? `Locked (${formatCountdown(secondsLeft)})` : 'Log in'}
        </Button>
      </form>
    </AuthLayout>
  )
}
