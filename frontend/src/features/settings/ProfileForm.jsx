import { Monitor, Moon, Sun } from 'lucide-react'
import { useEffect, useState } from 'react'
import Spinner from '@/components/common/Spinner'
import FormField from '@/components/forms/FormField'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { useAuth } from '@/context/AuthContext'
import { currencyService } from '@/services/currencyService'
import { userService } from '@/services/userService'
import { getErrorMessage, getFieldErrors } from '@/utils/errors'

export default function ProfileForm() {
  const { user, updateUser } = useAuth()
  const [form, setForm] = useState({ fullName: user.fullName, baseCurrency: user.baseCurrency, theme: user.theme })
  const [currencies, setCurrencies] = useState([])
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState({ type: '', text: '' })
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    currencyService.list().then(setCurrencies).catch(() => {})
  }, [])

  const set = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }))

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    setErrors({})
    setMessage({ type: '', text: '' })
    try {
      const updated = await userService.updateMe(form)
      updateUser(updated)
      setMessage({ type: 'success', text: 'Profile saved.' })
    } catch (err) {
      setErrors(getFieldErrors(err))
      setMessage({ type: 'destructive', text: getErrorMessage(err) })
    } finally {
      setSaving(false)
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Profile</CardTitle>
        <CardDescription>Your name, reporting currency and appearance.</CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="max-w-md space-y-4">
          {message.text && <Alert variant={message.type}>{message.text}</Alert>}

          <FormField id="email" label="Email" hint="Email cannot be changed.">
            <Input id="email" value={user.email} disabled readOnly />
          </FormField>
          <FormField id="fullName" label="Full name" error={errors.fullName}>
            <Input id="fullName" value={form.fullName} onChange={set('fullName')} aria-invalid={!!errors.fullName} />
          </FormField>
          <FormField id="baseCurrency" label="Base currency" hint="Dashboard and reports are shown in this currency." error={errors.baseCurrency}>
            <Select id="baseCurrency" value={form.baseCurrency} onChange={set('baseCurrency')}>
              {currencies.length === 0 && <option value={form.baseCurrency}>{form.baseCurrency}</option>}
              {currencies.map((c) => (
                <option key={c.code} value={c.code}>
                  {c.code} – {c.name} ({c.symbol})
                </option>
              ))}
            </Select>
          </FormField>
          <FormField id="theme" label="Theme" error={errors.theme}>
            <Select id="theme" value={form.theme} onChange={set('theme')}>
              <option value="SYSTEM" icon={Monitor}>System</option>
              <option value="LIGHT" icon={Sun}>Light</option>
              <option value="DARK" icon={Moon}>Dark</option>
            </Select>
          </FormField>

          <Button type="submit" disabled={saving}>
            {saving && <Spinner />} Save changes
          </Button>
        </form>
      </CardContent>
    </Card>
  )
}
