import { useState } from 'react'
import Spinner from '@/components/common/Spinner'
import FormField from '@/components/forms/FormField'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { goalService } from '@/services/goalService'
import { getErrorMessage, getFieldErrors } from '@/utils/errors'

const today = () => new Date().toLocaleDateString('en-CA')

/** Add money to a goal (`mode` = deposit) or take it out (`mode` = withdraw). */
export default function MoveMoneyForm({ goal, mode, onSaved, onCancel }) {
  const deposit = mode === 'deposit'
  const [form, setForm] = useState({ amount: '', transactionDate: today() })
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
      await (deposit ? goalService.deposit(goal.id, form) : goalService.withdraw(goal.id, form))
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
        {deposit ? 'Add money to' : 'Take money out of'} {goal.name}
      </p>
      {message && <Alert variant="destructive">{message}</Alert>}
      <div className="grid grid-cols-2 gap-3">
        <FormField id="moveAmount" label="Amount" error={errors.amount}>
          <Input id="moveAmount" type="number" step="0.01" min="0" value={form.amount} onChange={set('amount')} aria-invalid={!!errors.amount} />
        </FormField>
        <FormField id="moveDate" label="Date" error={errors.transactionDate}>
          <Input id="moveDate" type="date" value={form.transactionDate} onChange={set('transactionDate')} />
        </FormField>
      </div>
      <div className="flex gap-2">
        <Button type="submit" disabled={saving}>
          {saving && <Spinner />} {deposit ? 'Add money' : 'Take out'}
        </Button>
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancel
        </Button>
      </div>
    </form>
  )
}
