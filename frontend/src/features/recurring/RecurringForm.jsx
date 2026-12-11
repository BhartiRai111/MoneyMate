import { ArrowDownRight, ArrowUpRight } from 'lucide-react'
import { useEffect, useState } from 'react'
import Spinner from '@/components/common/Spinner'
import FormField from '@/components/forms/FormField'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { useAuth } from '@/context/AuthContext'
import { categoryService } from '@/services/categoryService'
import { currencyService } from '@/services/currencyService'
import { recurringService } from '@/services/recurringService'
import { categoryIcon } from '@/utils/categoryIcons'
import { getErrorMessage, getFieldErrors } from '@/utils/errors'

const today = () => new Date().toLocaleDateString('en-CA') // yyyy-mm-dd in the user's local time

/** Used for both create (no `rule`) and edit. */
export default function RecurringForm({ rule, onSaved, onCancel }) {
  const { user } = useAuth()
  const editing = !!rule
  const [form, setForm] = useState({
    type: rule?.type ?? 'EXPENSE',
    categoryId: rule?.category.id ?? '',
    currencyCode: rule?.currencyCode ?? user.baseCurrency,
    amount: rule?.amount ?? '',
    description: rule?.description ?? '',
    mode: rule?.mode ?? 'AUTO_ADD',
    frequency: rule?.frequency ?? 'MONTHLY',
    intervalCount: rule?.intervalCount ?? 1,
    dayOfMonth: rule?.dayOfMonth ?? '',
    startDate: rule?.startDate ?? today(),
    endDate: rule?.endDate ?? '',
    remindDaysBefore: rule?.remindDaysBefore ?? 3,
  })
  const [categories, setCategories] = useState([])
  const [currencies, setCurrencies] = useState([])
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState('')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    currencyService.list().then(setCurrencies).catch(() => {})
  }, [])

  useEffect(() => {
    categoryService.list({ type: form.type }).then(setCategories).catch(() => {})
  }, [form.type])

  const set = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }))
  const changeType = (e) => setForm((f) => ({ ...f, type: e.target.value, categoryId: '' }))

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    setErrors({})
    setMessage('')
    const body = {
      ...form,
      categoryId: form.categoryId ? Number(form.categoryId) : null,
      amount: form.amount === '' ? null : form.amount,
      dayOfMonth: form.frequency === 'MONTHLY' && form.dayOfMonth !== '' ? Number(form.dayOfMonth) : null,
      endDate: form.endDate || null,
      intervalCount: Number(form.intervalCount),
      remindDaysBefore: Number(form.remindDaysBefore),
    }
    try {
      if (editing) {
        await recurringService.update(rule.id, body)
      } else {
        await recurringService.create(body)
      }
      onSaved()
    } catch (err) {
      setErrors(getFieldErrors(err))
      setMessage(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  const hasCurrent = categories.some((c) => c.id === rule?.category.id)

  return (
    <form onSubmit={handleSubmit} className="max-w-md space-y-4 rounded-2xl border-2 bg-card p-5">
      {message && <Alert variant="destructive">{message}</Alert>}

      <FormField id="rcMode" label="What should happen" error={errors.mode}>
        <Select id="rcMode" value={form.mode} onChange={set('mode')}>
          <option value="AUTO_ADD">Add the transaction automatically</option>
          <option value="REMIND_ONLY">Only remind me (I add the amount)</option>
        </Select>
      </FormField>
      <FormField id="rcType" label="Type" error={errors.type}>
        <Select id="rcType" value={form.type} onChange={changeType}>
          <option value="EXPENSE" icon={ArrowDownRight}>Expense</option>
          <option value="INCOME" icon={ArrowUpRight}>Income</option>
        </Select>
      </FormField>
      <FormField id="rcCategory" label="Category" error={errors.categoryId}>
        <Select id="rcCategory" value={form.categoryId} onChange={set('categoryId')}>
          <option value="">Select a category</option>
          {editing && !hasCurrent && form.type === rule.type && <option value={rule.category.id} icon={categoryIcon(rule.category.name)}>{rule.category.name}</option>}
          {categories.map((c) => (
            <option key={c.id} value={c.id} icon={categoryIcon(c.name)}>
              {c.name}
            </option>
          ))}
        </Select>
      </FormField>
      <div className="grid grid-cols-2 gap-3">
        <FormField id="rcAmount" label="Amount" hint={form.mode === 'REMIND_ONLY' ? 'Optional for bills that change.' : undefined} error={errors.amount}>
          <Input id="rcAmount" type="number" step="0.01" min="0" value={form.amount} onChange={set('amount')} aria-invalid={!!errors.amount} />
        </FormField>
        <FormField id="rcCurrency" label="Currency" error={errors.currencyCode}>
          <Select id="rcCurrency" value={form.currencyCode} onChange={set('currencyCode')}>
            {currencies.length === 0 && <option value={form.currencyCode}>{form.currencyCode}</option>}
            {currencies.map((c) => (
              <option key={c.code} value={c.code}>
                {c.code}
              </option>
            ))}
          </Select>
        </FormField>
      </div>
      <FormField id="rcDescription" label="Description" error={errors.description}>
        <Input id="rcDescription" value={form.description} onChange={set('description')} maxLength={500} placeholder="e.g. Rent, Salary, Electricity bill" />
      </FormField>
      <div className="grid grid-cols-2 gap-3">
        <FormField id="rcFrequency" label="Repeats" error={errors.frequency}>
          <Select id="rcFrequency" value={form.frequency} onChange={set('frequency')}>
            <option value="DAILY">Daily</option>
            <option value="WEEKLY">Weekly</option>
            <option value="MONTHLY">Monthly</option>
            <option value="YEARLY">Yearly</option>
          </Select>
        </FormField>
        <FormField id="rcInterval" label="Every" hint="1 = every period, 2 = every other" error={errors.intervalCount}>
          <Input id="rcInterval" type="number" min="1" max="12" value={form.intervalCount} onChange={set('intervalCount')} />
        </FormField>
      </div>
      {form.frequency === 'MONTHLY' && (
        <FormField id="rcDay" label="Day of month" hint="Empty = same day as the start date. Short months use their last day." error={errors.dayOfMonth}>
          <Input id="rcDay" type="number" min="1" max="31" value={form.dayOfMonth} onChange={set('dayOfMonth')} />
        </FormField>
      )}
      <div className="grid grid-cols-2 gap-3">
        <FormField id="rcStart" label="Start date" hint="Past dates are not back-filled." error={errors.startDate}>
          <Input id="rcStart" type="date" value={form.startDate} onChange={set('startDate')} />
        </FormField>
        <FormField id="rcEnd" label="End date (optional)" error={errors.endDate}>
          <Input id="rcEnd" type="date" value={form.endDate} onChange={set('endDate')} />
        </FormField>
      </div>
      {form.mode === 'REMIND_ONLY' && (
        <FormField id="rcRemind" label="Remind me (days before)" error={errors.remindDaysBefore}>
          <Input id="rcRemind" type="number" min="0" max="30" value={form.remindDaysBefore} onChange={set('remindDaysBefore')} />
        </FormField>
      )}

      <div className="flex gap-2">
        <Button type="submit" disabled={saving}>
          {saving && <Spinner />} {editing ? 'Save changes' : 'Add rule'}
        </Button>
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancel
        </Button>
      </div>
    </form>
  )
}
