import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import AuthLayout from '@/components/layout/AuthLayout'
import FormField from '@/components/forms/FormField'
import PasswordInput from '@/components/forms/PasswordInput'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { authService } from '@/services/authService'
import { ROUTES } from '@/constants/routes'
import { getErrorMessage, getFieldErrors } from '@/utils/errors'
import { PASSWORD_HINT, validateEmail, validatePassword } from '@/utils/validation'

export default function Register() {
  const navigate = useNavigate()
  const [form, setForm] = useState({ fullName: '', email: '', password: '', confirm: '' })
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const set = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }))

  const validate = () => {
    const next = {}
    if (!form.fullName.trim()) next.fullName = 'Name is required'
    const emailError = validateEmail(form.email)
    if (emailError) next.email = emailError
    const passwordError = validatePassword(form.password)
    if (passwordError) next.password = passwordError
    if (form.confirm !== form.password) next.confirm = 'Passwords do not match'
    return next
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    const clientErrors = validate()
    setErrors(clientErrors)
    setFormError('')
    if (Object.keys(clientErrors).length > 0) return

    setSubmitting(true)
    try {
      await authService.register({ fullName: form.fullName.trim(), email: form.email.trim(), password: form.password })
      navigate(ROUTES.VERIFY_EMAIL, { state: { email: form.email.trim(), justSent: true } })
    } catch (err) {
      setErrors(getFieldErrors(err))
      setFormError(getErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <AuthLayout
      title="Create your account"
      description="Track income, expenses and budgets in one place."
      footer={
        <>
          Already have an account?{' '}
          <Link to={ROUTES.LOGIN} className="font-medium text-primary hover:underline">
            Log in
          </Link>
        </>
      }
    >
      <form onSubmit={handleSubmit} className="space-y-4" noValidate>
        {formError && <Alert variant="destructive">{formError}</Alert>}

        <FormField id="fullName" label="Full name" error={errors.fullName}>
          <Input id="fullName" autoComplete="name" value={form.fullName} onChange={set('fullName')} aria-invalid={!!errors.fullName} />
        </FormField>
        <FormField id="email" label="Email" error={errors.email}>
          <Input id="email" type="email" autoComplete="email" value={form.email} onChange={set('email')} aria-invalid={!!errors.email} />
        </FormField>
        <FormField id="password" label="Password" error={errors.password} hint={PASSWORD_HINT}>
          <PasswordInput id="password" autoComplete="new-password" value={form.password} onChange={set('password')} aria-invalid={!!errors.password} />
        </FormField>
        <FormField id="confirm" label="Confirm password" error={errors.confirm}>
          <PasswordInput id="confirm" autoComplete="new-password" value={form.confirm} onChange={set('confirm')} aria-invalid={!!errors.confirm} />
        </FormField>

        <Button type="submit" className="w-full" disabled={submitting}>
          {submitting && <Spinner />} Create account
        </Button>
      </form>
    </AuthLayout>
  )
}
