import { useState } from 'react'
import Spinner from '@/components/common/Spinner'
import FormField from '@/components/forms/FormField'
import PasswordInput from '@/components/forms/PasswordInput'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { userService } from '@/services/userService'
import { getErrorMessage } from '@/utils/errors'
import { PASSWORD_HINT, validatePassword } from '@/utils/validation'

const EMPTY = { currentPassword: '', newPassword: '', confirm: '' }

export default function ChangePasswordForm() {
  const [form, setForm] = useState(EMPTY)
  const [message, setMessage] = useState({ type: '', text: '' })
  const [saving, setSaving] = useState(false)

  const set = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }))

  const handleSubmit = async (e) => {
    e.preventDefault()
    const problem = !form.currentPassword
      ? 'Enter your current password'
      : validatePassword(form.newPassword) || (form.confirm !== form.newPassword ? 'Passwords do not match' : '')
    if (problem) {
      setMessage({ type: 'destructive', text: problem })
      return
    }
    setSaving(true)
    setMessage({ type: '', text: '' })
    try {
      const data = await userService.changePassword({ currentPassword: form.currentPassword, newPassword: form.newPassword })
      setMessage({ type: 'success', text: data.message })
      setForm(EMPTY)
    } catch (err) {
      setMessage({ type: 'destructive', text: getErrorMessage(err) })
    } finally {
      setSaving(false)
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Change password</CardTitle>
        <CardDescription>Other devices are logged out when you change it.</CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="max-w-md space-y-4" noValidate>
          {message.text && <Alert variant={message.type}>{message.text}</Alert>}
          <FormField id="currentPassword" label="Current password">
            <PasswordInput id="currentPassword" autoComplete="current-password" value={form.currentPassword} onChange={set('currentPassword')} />
          </FormField>
          <FormField id="newPassword" label="New password" hint={PASSWORD_HINT}>
            <PasswordInput id="newPassword" autoComplete="new-password" value={form.newPassword} onChange={set('newPassword')} />
          </FormField>
          <FormField id="confirmPassword" label="Confirm new password">
            <PasswordInput id="confirmPassword" autoComplete="new-password" value={form.confirm} onChange={set('confirm')} />
          </FormField>
          <Button type="submit" disabled={saving}>
            {saving && <Spinner />} Update password
          </Button>
        </form>
      </CardContent>
    </Card>
  )
}
