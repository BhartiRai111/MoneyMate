import { useCallback, useEffect, useState } from 'react'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { useAuth } from '@/context/AuthContext'
import BudgetForm from '@/features/budgets/BudgetForm'
import { budgetService } from '@/services/budgetService'
import { getErrorMessage } from '@/utils/errors'
import { formatMoney } from '@/utils/format'

const currentMonth = () => new Date().toLocaleDateString('en-CA').slice(0, 7) // yyyy-mm

export default function Budgets() {
  const { user } = useAuth()
  const [period, setPeriod] = useState(currentMonth())
  const [budgets, setBudgets] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [editor, setEditor] = useState(null) // null = closed, {} = new, budget = edit
  const [year, month] = period.split('-').map(Number)

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      setBudgets(await budgetService.list({ month, year }))
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [month, year])

  useEffect(() => {
    load()
  }, [load])

  const handleSaved = () => {
    setEditor(null)
    load()
  }

  const handleDelete = async (b) => {
    if (!window.confirm('Delete this budget?')) return
    setError('')
    try {
      await budgetService.remove(b.id)
      await load()
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  const money = (value) => formatMoney(value, user.baseCurrency)

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold">Budgets</h1>
          <p className="text-sm text-muted-foreground">
            Monthly limits in {user.baseCurrency} (approx., at current rates). Savings are not counted.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Input aria-label="Month" type="month" className="w-44" value={period} onChange={(e) => e.target.value && setPeriod(e.target.value)} />
          <Button onClick={() => setEditor({})}>Add budget</Button>
        </div>
      </div>

      {editor && (
        <BudgetForm
          key={editor.id ?? 'new'}
          budget={editor.id ? editor : null}
          month={month}
          year={year}
          onSaved={handleSaved}
          onCancel={() => setEditor(null)}
        />
      )}

      {error && <Alert variant="destructive">{error}</Alert>}

      <Card>
        <CardContent>
          {loading ? (
            <Spinner />
          ) : budgets.length === 0 ? (
            <p className="text-sm text-muted-foreground">No budgets for this month yet.</p>
          ) : (
            <ul className="space-y-4">
              {budgets.map((b) => {
                const percent = Number(b.usagePercent)
                const barColor = percent >= 100 ? 'bg-destructive' : percent >= 80 ? 'bg-amber-500' : 'bg-primary'
                return (
                  <li key={b.id} className="space-y-2">
                    <div className="flex items-center justify-between gap-3">
                      <p className="font-medium">{b.categoryName ?? 'Overall'}</p>
                      <div className="flex gap-2">
                        <Button size="sm" variant="outline" onClick={() => setEditor(b)}>
                          Edit
                        </Button>
                        <Button size="sm" variant="outline" onClick={() => handleDelete(b)}>
                          Delete
                        </Button>
                      </div>
                    </div>
                    <div className="h-2 overflow-hidden rounded-full bg-muted">
                      <div className={`h-full ${barColor}`} style={{ width: `${Math.min(percent, 100)}%` }} />
                    </div>
                    <p className="text-sm text-muted-foreground">
                      {money(b.spent)} of {money(b.amount)} · {b.usagePercent}% used ·{' '}
                      {Number(b.remaining) >= 0 ? `${money(b.remaining)} left` : `${money(-b.remaining)} over`}
                    </p>
                  </li>
                )
              })}
            </ul>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
