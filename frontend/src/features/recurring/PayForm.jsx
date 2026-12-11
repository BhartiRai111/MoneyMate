import { useState } from 'react'
import Spinner from '@/components/common/Spinner'
import FormField from '@/components/forms/FormField'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { recurringService } from '@/services/recurringService'
import { getErrorMessage, getFieldErrors } from '@/utils/errors'

const today = () => new Date().toLocaleDateString('en-CA')

/** "I paid this bill": adds the transaction for the current due date and moves the rule to the next one. */
export default function PayForm({ rule, onSaved, onCancel }) {
  const [form, setForm] = useState({ amount: rule.amount ?? '', transactionDate: today() })
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState('')
  const [saving, setSaving] = useState(false)

  const set = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }))

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    setErrors({})
    setMessage('')
    try {
      await recurringService.pay(rule.id, form)
      onSaved()
    } catch (err) {
      setErrors(getFieldErrors(err))
      setMessage(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="max-w-md space-y-4 rounded-2xl border-2 bg-card p-5">
      <p className="text-sm font-medium">
        Pay: {rule.description || rule.category.name} (due {rule.nextRunDate})
      </p>
      {message && <Alert variant="destructive">{message}</Alert>}
      <div className="grid grid-cols-2 gap-3">
        <FormField id="payAmount" label={`Amount (${rule.currencyCode})`} error={errors.amount}>
          <Input id="payAmount" type="number" step="0.01" min="0" value={form.amount} onChange={set('amount')} aria-invalid={!!errors.amount} />
        </FormField>
        <FormField id="payDate" label="Paid on" error={errors.transactionDate}>
          <Input id="payDate" type="date" value={form.transactionDate} onChange={set('transactionDate')} />
        </FormField>
      </div>
      <div className="flex gap-2">
        <Button type="submit" disabled={saving}>
          {saving && <Spinner />} Add transaction
        </Button>
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancel
        </Button>
      </div>
    </form>
  )
}
