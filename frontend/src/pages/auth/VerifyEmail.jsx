import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import AuthLayout from '@/components/layout/AuthLayout'
import FormField from '@/components/forms/FormField'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import useCountdown from '@/hooks/useCountdown'
import { authService } from '@/services/authService'
import { ROUTES } from '@/constants/routes'
import { getApiError, getErrorMessage } from '@/utils/errors'
import { validateEmail, validateOtp } from '@/utils/validation'

const RESEND_COOLDOWN_MS = 60_000

export default function VerifyEmail() {
  const navigate = useNavigate()
  const location = useLocation()
  const initialEmail = location.state?.email || ''
  const justSent = !!location.state?.justSent

  const [email, setEmail] = useState(initialEmail)
  const [otp, setOtp] = useState('')
  const [error, setError] = useState('')
  const [info, setInfo] = useState(justSent ? 'We sent a 6-digit code to your email. It is valid for 5 minutes.' : '')
  const [submitting, setSubmitting] = useState(false)
  const [resending, setResending] = useState(false)
  const [resendAt, setResendAt] = useState(() => (justSent ? Date.now() + RESEND_COOLDOWN_MS : 0))

  const cooldown = useCountdown(resendAt)

  const handleVerify = async (e) => {
    e.preventDefault()
    const problem = validateEmail(email) || validateOtp(otp)
    if (problem) {
      setError(problem)
      return
    }
    setError('')
    setSubmitting(true)
    try {
      await authService.verifyOtp(email.trim(), otp)
      navigate(ROUTES.LOGIN, { replace: true, state: { message: 'Email verified. You can log in now.' } })
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  const handleResend = async () => {
    const problem = validateEmail(email)
    if (problem) {
      setError(problem)
      return
    }
    setError('')
    setResending(true)
    try {
      await authService.resendOtp(email.trim())
      setInfo('If this email needs verification, a new code has been sent.')
      setResendAt(Date.now() + RESEND_COOLDOWN_MS)
    } catch (err) {
      const api = getApiError(err)
      if (api?.retryAfterSeconds) setResendAt(Date.now() + api.retryAfterSeconds * 1000)
      setError(getErrorMessage(err))
    } finally {
      setResending(false)
    }
  }

  return (
    <AuthLayout
      title="Verify your email"
      description="Enter the 6-digit code we emailed you."
      footer={
        <Link to={ROUTES.LOGIN} className="font-medium text-primary hover:underline">
          Back to log in
        </Link>
      }
    >
      <form onSubmit={handleVerify} className="space-y-4" noValidate>
        {info && <Alert variant="info">{info}</Alert>}
        {error && <Alert variant="destructive">{error}</Alert>}

        {!initialEmail && (
          <FormField id="email" label="Email">
            <Input id="email" type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} />
          </FormField>
        )}
        {initialEmail && <p className="text-sm text-muted-foreground">Code sent to <span className="font-medium text-foreground">{initialEmail}</span></p>}

        <FormField id="otp" label="Verification code">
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

        <Button type="submit" className="w-full" disabled={submitting || otp.length !== 6}>
          {submitting && <Spinner />} Verify email
        </Button>

        <div className="text-center text-sm">
          <Button type="button" variant="link" disabled={resending || cooldown > 0} onClick={handleResend}>
            {cooldown > 0 ? `Resend code in ${cooldown}s` : 'Send a new code'}
          </Button>
        </div>
      </form>
    </AuthLayout>
  )
}
