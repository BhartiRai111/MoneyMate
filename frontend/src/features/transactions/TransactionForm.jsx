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
import { tagService } from '@/services/tagService'
import { transactionService } from '@/services/transactionService'
import { categoryIcon } from '@/utils/categoryIcons'
import { getErrorMessage, getFieldErrors } from '@/utils/errors'

const today = () => new Date().toLocaleDateString('en-CA') // yyyy-mm-dd in the user's local time

/** Used for both create (no `transaction`) and edit. */
export default function TransactionForm({ transaction, onSaved, onCancel }) {
  const { user } = useAuth()
  const editing = !!transaction
  const [form, setForm] = useState({
    type: transaction?.type ?? 'EXPENSE',
    categoryId: transaction?.category.id ?? '',
    currencyCode: transaction?.currencyCode ?? user.baseCurrency,
    amount: transaction?.amount ?? '',
    transactionDate: transaction?.transactionDate ?? today(),
    description: transaction?.description ?? '',
    tagIds: transaction?.tags.map((t) => t.id) ?? [],
  })
  const [categories, setCategories] = useState([])
  const [currencies, setCurrencies] = useState([])
  const [tags, setTags] = useState([])
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState('')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    currencyService.list().then(setCurrencies).catch(() => {})
    tagService.list().then(setTags).catch(() => {})
  }, [])

  useEffect(() => {
    categoryService.list({ type: form.type }).then(setCategories).catch(() => {})
  }, [form.type])

  const set = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }))

  const toggleTag = (id) =>
    setForm((f) => ({ ...f, tagIds: f.tagIds.includes(id) ? f.tagIds.filter((t) => t !== id) : [...f.tagIds, id] }))

  // Categories belong to one type, so changing the type clears the chosen category.
  const changeType = (e) => setForm((f) => ({ ...f, type: e.target.value, categoryId: '' }))

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    setErrors({})
    setMessage('')
    const body = { ...form, categoryId: form.categoryId ? Number(form.categoryId) : null }
    try {
      if (editing) {
        await transactionService.update(transaction.id, body)
      } else {
        await transactionService.create(body)
      }
      onSaved()
    } catch (err) {
      setErrors(getFieldErrors(err))
      setMessage(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  // An archived category of the transaction being edited is not in the list, so show it as an extra option.
  const hasCurrent = categories.some((c) => c.id === transaction?.category.id)

  return (
    <form onSubmit={handleSubmit} className="max-w-md space-y-4 rounded-2xl border-2 bg-card p-5">
      {message && <Alert variant="destructive">{message}</Alert>}

      <FormField id="txType" label="Type" error={errors.type}>
        <Select id="txType" value={form.type} onChange={changeType}>
          <option value="EXPENSE" icon={ArrowDownRight}>Expense</option>
          <option value="INCOME" icon={ArrowUpRight}>Income</option>
        </Select>
      </FormField>
      <FormField id="txCategory" label="Category" error={errors.categoryId}>
        <Select id="txCategory" value={form.categoryId} onChange={set('categoryId')}>
          <option value="">Select a category</option>
          {editing && !hasCurrent && form.type === transaction.type && (
            <option value={transaction.category.id} icon={categoryIcon(transaction.category.name)}>{transaction.category.name}</option>
          )}
          {categories.map((c) => (
            <option key={c.id} value={c.id} icon={categoryIcon(c.name)}>
              {c.name}
            </option>
          ))}
        </Select>
      </FormField>
      <div className="grid grid-cols-2 gap-3">
        <FormField id="txAmount" label="Amount" error={errors.amount}>
          <Input id="txAmount" type="number" step="0.01" min="0" value={form.amount} onChange={set('amount')} aria-invalid={!!errors.amount} />
        </FormField>
        <FormField id="txCurrency" label="Currency" error={errors.currencyCode}>
          <Select id="txCurrency" value={form.currencyCode} onChange={set('currencyCode')}>
            {currencies.length === 0 && <option value={form.currencyCode}>{form.currencyCode}</option>}
            {currencies.map((c) => (
              <option key={c.code} value={c.code}>
                {c.code}
              </option>
            ))}
          </Select>
        </FormField>
      </div>
      <FormField id="txDate" label="Date" error={errors.transactionDate}>
        <Input id="txDate" type="date" value={form.transactionDate} onChange={set('transactionDate')} aria-invalid={!!errors.transactionDate} />
      </FormField>
      <FormField id="txDescription" label="Description" error={errors.description}>
        <Input id="txDescription" value={form.description} onChange={set('description')} maxLength={500} />
      </FormField>

      {tags.length > 0 && (
        <FormField id="txTags" label="Tags" error={errors.tagIds}>
          <div className="flex flex-wrap gap-2">
            {tags.map((t) => (
              <Button key={t.id} type="button" size="sm" variant={form.tagIds.includes(t.id) ? 'default' : 'outline'} onClick={() => toggleTag(t.id)}>
                {t.name}
              </Button>
            ))}
          </div>
        </FormField>
      )}

      <div className="flex gap-2">
        <Button type="submit" disabled={saving}>
          {saving && <Spinner />} {editing ? 'Save changes' : 'Add transaction'}
        </Button>
        <Button type="button" variant="outline" onClick={onCancel}>
          Cancel
        </Button>
      </div>
    </form>
  )
}
