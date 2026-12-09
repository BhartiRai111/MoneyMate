import { useState } from 'react'
import Spinner from '@/components/common/Spinner'
import FormField from '@/components/forms/FormField'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { categoryService } from '@/services/categoryService'
import { getErrorMessage, getFieldErrors } from '@/utils/errors'

const selectClass =
  'flex h-9 w-full rounded-md border border-input bg-background px-3 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring'

/** Used for both create (no `category`) and edit. Type cannot be changed on an existing category. */
export default function CategoryForm({ category, defaultType, onSaved, onCancel }) {
  const editing = !!category
  const [form, setForm] = useState({
    name: category?.name ?? '',
    type: category?.type ?? defaultType,
    color: category?.color ?? '#6366f1',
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
    try {
      if (editing) {
        await categoryService.update(category.id, { name: form.name, color: form.color, icon: category.icon })
      } else {
        await categoryService.create(form)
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
    <form onSubmit={handleSubmit} className="max-w-md space-y-4">
      {message && <Alert variant="destructive">{message}</Alert>}

      <FormField id="categoryName" label="Name" error={errors.name}>
        <Input id="categoryName" value={form.name} onChange={set('name')} maxLength={80} aria-invalid={!!errors.name} />
      </FormField>
      <FormField id="categoryType" label="Type" error={errors.type}>
        <select id="categoryType" className={selectClass} value={form.type} onChange={set('type')} disabled={editing}>
          <option value="EXPENSE">Expense</option>
          <option value="INCOME">Income</option>
        </select>
      </FormField>
      <FormField id="categoryColor" label="Colour" error={errors.color}>
        <Input id="categoryColor" type="color" value={form.color} onChange={set('color')} className="h-9 w-16 p-1" />
      </FormField>

      <div className="flex gap-2">
        <Button type="submit" disabled={saving}>
          {saving && <Spinner />} {editing ? 'Save changes' : 'Add category'}
        </Button>
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancel
        </Button>
      </div>
    </form>
  )
}
