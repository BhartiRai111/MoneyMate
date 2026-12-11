import { useState } from 'react'
import Spinner from '@/components/common/Spinner'
import FormField from '@/components/forms/FormField'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { tagService } from '@/services/tagService'
import { getErrorMessage, getFieldErrors } from '@/utils/errors'

/** Used for both create (no `tag`) and edit. */
export default function TagForm({ tag, onSaved, onCancel }) {
  const editing = !!tag
  const [form, setForm] = useState({ name: tag?.name ?? '', color: tag?.color ?? '#6366f1' })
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
        await tagService.update(tag.id, form)
      } else {
        await tagService.create(form)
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
      <FormField id="tagName" label="Name" error={errors.name}>
        <Input id="tagName" value={form.name} onChange={set('name')} maxLength={40} placeholder="e.g. goa-trip" aria-invalid={!!errors.name} />
      </FormField>
      <FormField id="tagColor" label="Colour" error={errors.color}>
        <Input id="tagColor" type="color" value={form.color} onChange={set('color')} className="h-9 w-16 p-1" />
      </FormField>
      <div className="flex gap-2">
        <Button type="submit" disabled={saving}>
          {saving && <Spinner />} {editing ? 'Save changes' : 'Add tag'}
        </Button>
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancel
        </Button>
      </div>
    </form>
  )
}
