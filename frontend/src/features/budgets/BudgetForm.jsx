import { useEffect, useState } from 'react'
import Spinner from '@/components/common/Spinner'
import FormField from '@/components/forms/FormField'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { budgetService } from '@/services/budgetService'
import { categoryService } from '@/services/categoryService'
import { getErrorMessage, getFieldErrors } from '@/utils/errors'

const selectClass =
  'flex h-9 w-full rounded-md border border-input bg-background px-3 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring'

/** Create (no `budget`) or change the amount of an existing budget. Category and month cannot be changed. */
export default function BudgetForm({ budget, month, year, onSaved, onCancel }) {
  const editing = !!budget
  const [form, setForm] = useState({ categoryId: '', amount: budget?.amount ?? '' })
  const [categories, setCategories] = useState([])
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState('')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    categoryService.list({ type: 'EXPENSE' }).then(setCategories).catch(() => {})
  }, [])

  const set = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }))

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    setErrors({})
    setMessage('')
    try {
      if (editing) {
        await budgetService.update(budget.id, { amount: form.amount })
      } else {
        await budgetService.create({ categoryId: form.categoryId ? Number(form.categoryId) : null, amount: form.amount, month, year })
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
    <form onSubmit={handleSubmit} className="max-w-md space-y-4 rounded-md border p-4">
      {message && <Alert variant="destructive">{message}</Alert>}

      {!editing && (
        <FormField id="budgetCategory" label="Category" hint="Leave empty for the overall monthly budget." error={errors.categoryId}>
          <select id="budgetCategory" className={selectClass} value={form.categoryId} onChange={set('categoryId')}>
            <option value="">Overall (all spending)</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </FormField>
      )}
      <FormField id="budgetAmount" label="Monthly limit" error={errors.amount}>
        <Input id="budgetAmount" type="number" step="0.01" min="0" value={form.amount} onChange={set('amount')} aria-invalid={!!errors.amount} />
      </FormField>

      <div className="flex gap-2">
        <Button type="submit" disabled={saving}>
          {saving && <Spinner />} {editing ? 'Save changes' : 'Add budget'}
        </Button>
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancel
        </Button>
      </div>
    </form>
  )
}
