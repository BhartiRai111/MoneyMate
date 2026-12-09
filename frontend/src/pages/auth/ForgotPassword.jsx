import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import AuthLayout from '@/components/layout/AuthLayout'
import FormField from '@/components/forms/FormField'
import PasswordInput from '@/components/forms/PasswordInput'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import useCountdown from '@/hooks/useCountdown'
import { authService } from '@/services/authService'
import { ROUTES } from '@/constants/routes'
import { getErrorMessage } from '@/utils/errors'
import { PASSWORD_HINT, validateEmail, validateOtp, validatePassword } from '@/utils/validation'

const RESEND_COOLDOWN_MS = 60_000

// Step 1: enter email -> we email a code.  Step 2: enter code + new password.
export default function ForgotPassword() {
  const navigate = useNavigate()
  const [step, setStep] = useState('email')
  const [email, setEmail] = useState('')
  const [otp, setOtp] = useState('')
  const [password, setPassword] = useState('')
  const [confirm, setConfirm] = useState('')
  const [error, setError] = useState('')
  const [info, setInfo] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [resendAt, setResendAt] = useState(0)
  const cooldown = useCountdown(resendAt)

  const sendCode = async (e) => {
    e?.preventDefault()
    const problem = validateEmail(email)
    if (problem) {
      setError(problem)
      return
    }
    setError('')
    setSubmitting(true)
    try {
      await authService.forgotPassword(email.trim())
      setInfo('If an account exists for this email, a reset code has been sent. It is valid for 5 minutes.')
      setResendAt(Date.now() + RESEND_COOLDOWN_MS)
      setStep('reset')
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  const resetPassword = async (e) => {
    e.preventDefault()
    const problem = validateOtp(otp) || validatePassword(password) || (confirm !== password ? 'Passwords do not match' : '')
    if (problem) {
      setError(problem)
      return
    }
    setError('')
    setSubmitting(true)
    try {
      await authService.resetPassword({ email: email.trim(), otp, newPassword: password })
      navigate(ROUTES.LOGIN, { replace: true, state: { message: 'Password updated. Log in with your new password.' } })
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout
      title="Reset your password"
      description={step === 'email' ? 'We will email you a 6-digit code.' : 'Enter the code and choose a new password.'}
      footer={
        <Link to={ROUTES.LOGIN} className="font-medium text-primary hover:underline">
          Back to log in
        </Link>
      }
    >
      {step === 'email' ? (
        <form onSubmit={sendCode} className="space-y-4" noValidate>
          {error && <Alert variant="destructive">{error}</Alert>}
          <FormField id="email" label="Email">
            <Input id="email" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} />
          </FormField>
          <Button type="submit" className="w-full" disabled={submitting}>
            {submitting && <Spinner />} Send code
          </Button>
        </form>
      ) : (
        <form onSubmit={resetPassword} className="space-y-4" noValidate>
          {info && <Alert variant="info">{info}</Alert>}
          {error && <Alert variant="destructive">{error}</Alert>}
          <FormField id="otp" label="Reset code">
            <Input
              id="otp"
              inputMode="numeric"
              autoComplete="one-time-code"
              maxLength={6}
              placeholder="123456"
              className="text-center font-mono text-lg tracking-[0.4em]"
              value={otp}
              onChange={(e) => setOtp(e.target.value.replace(/\D/g, ''))}
            />
          </FormField>
          <FormField id="password" label="New password" hint={PASSWORD_HINT}>
            <PasswordInput id="password" autoComplete="new-password" value={password} onChange={(e) => setPassword(e.target.value)} />
          </FormField>
          <FormField id="confirm" label="Confirm new password">
            <PasswordInput id="confirm" autoComplete="new-password" value={confirm} onChange={(e) => setConfirm(e.target.value)} />
          </FormField>
          <Button type="submit" className="w-full" disabled={submitting || otp.length !== 6}>
            {submitting && <Spinner />} Update password
          </Button>
          <div className="text-center">
            <Button type="button" variant="link" disabled={submitting || cooldown > 0} onClick={sendCode}>
              {cooldown > 0 ? `Resend code in ${cooldown}s` : 'Send a new code'}
            </Button>
          </div>
        </form>
      )}
    </AuthLayout>
  )
}
