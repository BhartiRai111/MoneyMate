import { ArrowDownRight, ArrowUpRight } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import TransactionForm from '@/features/transactions/TransactionForm'
import { categoryService } from '@/services/categoryService'
import { tagService } from '@/services/tagService'
import { transactionService } from '@/services/transactionService'
import { categoryIcon } from '@/utils/categoryIcons'
import { getErrorMessage } from '@/utils/errors'

const PAGE_SIZE = 20
const emptyFilters = { type: '', categoryId: '', tagId: '', from: '', to: '', search: '' }

const formatAmount = (t) =>
  `${t.type === 'INCOME' ? '+' : '-'} ${Number(t.amount).toLocaleString(undefined, { maximumFractionDigits: 4 })} ${t.currencyCode}`

export default function Transactions() {
  const [filters, setFilters] = useState(emptyFilters)
  const [page, setPage] = useState(0)
  const [data, setData] = useState({ items: [], totalItems: 0, totalPages: 0 })
  const [categories, setCategories] = useState([])
  const [tags, setTags] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [editor, setEditor] = useState(null) // null = closed, {} = new, transaction = edit

  useEffect(() => {
    categoryService.list({ includeArchived: true }).then(setCategories).catch(() => {})
    tagService.list().then(setTags).catch(() => {})
  }, [])

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    const params = { page, size: PAGE_SIZE }
    Object.entries(filters).forEach(([key, value]) => {
      if (value) params[key] = value
    })
    try {
      setData(await transactionService.list(params))
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [filters, page])

  useEffect(() => {
    load()
  }, [load])

  const setFilter = (field) => (e) => {
    setPage(0)
    setFilters((f) => ({ ...f, [field]: e.target.value }))
  }

  const handleSaved = () => {
    setEditor(null)
    load()
  }

  const handleDelete = async (t) => {
    if (!window.confirm('Delete this transaction?')) return
    setError('')
    try {
      await transactionService.remove(t.id)
      await load()
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  const visibleCategories = categories.filter((c) => !filters.type || c.type === filters.type)

  return (
    <div className="space-y-4">
      <div className="flex items-start justify-between gap-2">
        <div>
          <h1 className="text-2xl font-semibold">Transactions</h1>
          <p className="text-sm text-muted-foreground">Your income and expenses, newest first.</p>
        </div>
        <Button onClick={() => setEditor({})}>Add transaction</Button>
      </div>

      {editor && (
        <TransactionForm
          key={editor.id ?? 'new'}
          transaction={editor.id ? editor : null}
          onSaved={handleSaved}
          onCancel={() => setEditor(null)}
        />
      )}

      <Card>
        <CardContent>
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6">
            <Select aria-label="Type" value={filters.type} onChange={(e) => {
              setPage(0)
              setFilters((f) => ({ ...f, type: e.target.value, categoryId: '' }))
            }}>
              <option value="">All types</option>
              <option value="EXPENSE" icon={ArrowDownRight}>Expense</option>
              <option value="INCOME" icon={ArrowUpRight}>Income</option>
            </Select>
            <Select aria-label="Category" value={filters.categoryId} onChange={setFilter('categoryId')}>
              <option value="">All categories</option>
              {visibleCategories.map((c) => (
                <option key={c.id} value={c.id} icon={categoryIcon(c.name)}>
                  {c.name}
                </option>
              ))}
            </Select>
            <Select aria-label="Tag" value={filters.tagId} onChange={setFilter('tagId')}>
              <option value="">All tags</option>
              {tags.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.name}
                </option>
              ))}
            </Select>
            <Input aria-label="From date" type="date" value={filters.from} onChange={setFilter('from')} />
            <Input aria-label="To date" type="date" value={filters.to} onChange={setFilter('to')} />
            <Input aria-label="Search" placeholder="Search description" value={filters.search} onChange={setFilter('search')} />
          </div>
        </CardContent>
      </Card>

      {error && <Alert variant="destructive">{error}</Alert>}

      <Card>
        <CardContent className="space-y-4">
          {loading ? (
            <Spinner />
          ) : data.items.length === 0 ? (
            <p className="text-sm text-muted-foreground">No transactions found.</p>
          ) : (
            <ul className="divide-y">
              {data.items.map((t) => {
                const Icon = categoryIcon(t.category.name)
                return (
                  <li key={t.id} className="flex flex-wrap items-center gap-3 py-3">
                    <span className="flex size-9 shrink-0 items-center justify-center rounded-xl bg-muted">
                      <Icon className="size-4 text-muted-foreground" />
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-medium">{t.description || t.category.name}</p>
                      <p className="text-xs text-muted-foreground">
                        {t.category.name}
                        {t.goalId && ' · savings goal'}
                      </p>
                    </div>
                    <div className="hidden flex-wrap gap-1 md:flex md:w-44">
                      {t.tags.map((tag) => (
                        <span key={tag.id} className="rounded-full bg-muted px-2.5 py-0.5 text-xs">
                          {tag.name}
                        </span>
                      ))}
                    </div>
                    <span className="w-24 text-sm text-muted-foreground">{t.transactionDate}</span>
                    <span className={`w-32 text-right font-semibold ${t.type === 'INCOME' ? 'text-income' : 'text-expense'}`}>{formatAmount(t)}</span>
                    <div className="flex items-center gap-2">
                      {!t.goalId && (
                        <Button size="sm" variant="outline" onClick={() => setEditor(t)}>
                          Edit
                        </Button>
                      )}
                      <Button size="sm" variant="outline" onClick={() => handleDelete(t)}>
                        Delete
                      </Button>
                    </div>
                  </li>
                )
              })}
            </ul>
          )}

          {data.totalPages > 1 && (
            <div className="flex items-center justify-between text-sm">
              <span className="text-muted-foreground">
                Page {page + 1} of {data.totalPages} · {data.totalItems} transactions
              </span>
              <div className="flex gap-2">
                <Button size="sm" variant="outline" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                  Previous
                </Button>
                <Button size="sm" variant="outline" disabled={page + 1 >= data.totalPages} onClick={() => setPage((p) => p + 1)}>
                  Next
                </Button>
              </div>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
