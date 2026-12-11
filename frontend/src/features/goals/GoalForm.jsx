import { useState } from 'react'
import Spinner from '@/components/common/Spinner'
import FormField from '@/components/forms/FormField'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { useAuth } from '@/context/AuthContext'
import { goalService } from '@/services/goalService'
import { getErrorMessage, getFieldErrors } from '@/utils/errors'

/** Used for both create (no `goal`) and edit. */
export default function GoalForm({ goal, onSaved, onCancel }) {
  const { user } = useAuth()
  const editing = !!goal
  const [form, setForm] = useState({
    name: goal?.name ?? '',
    targetAmount: goal?.targetAmount ?? '',
    targetDate: goal?.targetDate ?? '',
    color: goal?.color ?? '#10b981',
  })
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState('')
  const [saving, setSaving] = useState(false)

  const set = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }))

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    setErrors({})
    setMessage('')
    const body = { ...form, targetDate: form.targetDate || null, icon: goal?.icon ?? null }
    try {
      if (editing) {
        await goalService.update(goal.id, body)
      } else {
        await goalService.create(body)
      }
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
      {message && <Alert variant="destructive">{message}</Alert>}
      <FormField id="goalName" label="Goal name" error={errors.name}>
        <Input id="goalName" value={form.name} onChange={set('name')} maxLength={100} placeholder="e.g. Goa trip, Emergency fund" aria-invalid={!!errors.name} />
      </FormField>
      <div className="grid grid-cols-2 gap-3">
        <FormField id="goalTarget" label={`Target (${user.baseCurrency})`} error={errors.targetAmount}>
          <Input id="goalTarget" type="number" step="0.01" min="0" value={form.targetAmount} onChange={set('targetAmount')} aria-invalid={!!errors.targetAmount} />
        </FormField>
        <FormField id="goalDate" label="Target date (optional)" error={errors.targetDate}>
          <Input id="goalDate" type="date" value={form.targetDate} onChange={set('targetDate')} />
        </FormField>
      </div>
      <FormField id="goalColor" label="Colour" error={errors.color}>
        <Input id="goalColor" type="color" value={form.color} onChange={set('color')} className="h-9 w-16 p-1" />
      </FormField>
      <div className="flex gap-2">
        <Button type="submit" disabled={saving}>
          {saving && <Spinner />} {editing ? 'Save changes' : 'Add goal'}
        </Button>
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancel
        </Button>
      </div>
    </form>
  )
}
