import { Wallet } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { useAuth } from '@/context/AuthContext'
import BudgetForm from '@/features/budgets/BudgetForm'
import { cn } from '@/lib/utils'
import { budgetService } from '@/services/budgetService'
import { categoryIcon } from '@/utils/categoryIcons'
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

      {loading ? (
        <Spinner />
      ) : budgets.length === 0 ? (
        <Card>
          <CardContent>
            <p className="text-sm text-muted-foreground">No budgets for this month yet.</p>
          </CardContent>
        </Card>
      ) : (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {[...budgets]
            .sort((a, b) => (a.categoryName == null ? -1 : 0) - (b.categoryName == null ? -1 : 0))
            .map((b) => {
              const percent = Number(b.usagePercent)
              const overall = b.categoryName == null
              const Icon = overall ? Wallet : categoryIcon(b.categoryName)
              const barColor = percent >= 100 ? 'bg-destructive' : percent >= 80 ? 'bg-amber-500' : 'bg-income'
              const textColor = percent >= 100 ? 'text-destructive' : percent >= 80 ? 'text-amber-500' : 'text-income'
              return (
                <Card key={b.id} className={cn(overall && 'border-0 bg-tone-green md:col-span-2 xl:col-span-3')}>
                  <CardContent className="space-y-3">
                    <div className="flex items-center gap-3">
                      <span className="flex size-9 shrink-0 items-center justify-center rounded-xl bg-background/60">
                        <Icon className="size-4 text-foreground/70" />
                      </span>
                      <div className="min-w-0 flex-1">
                        <p className="font-medium">{b.categoryName ?? 'Overall monthly budget'}</p>
                        <p className="text-xs text-muted-foreground">
                          {money(b.spent)} of {money(b.amount)}
                        </p>
                      </div>
                      <span className={cn('text-sm font-semibold', textColor)}>{b.usagePercent}%</span>
                    </div>
                    <div className="h-2.5 overflow-hidden rounded-full bg-foreground/10">
                      <div className={`h-full rounded-full ${barColor}`} style={{ width: `${Math.min(percent, 100)}%` }} />
                    </div>
                    <div className="flex items-center justify-between gap-3">
                      <p className="text-sm text-muted-foreground">
                        {Number(b.remaining) >= 0 ? `${money(b.remaining)} left` : `${money(-b.remaining)} over budget`}
                      </p>
                      <div className="flex gap-2">
                        <Button size="sm" variant="outline" onClick={() => setEditor(b)}>
                          Edit
                        </Button>
                        <Button size="sm" variant="outline" onClick={() => handleDelete(b)}>
                          Delete
                        </Button>
                      </div>
                    </div>
                  </CardContent>
                </Card>
              )
            })}
        </div>
      )}
    </div>
  )
}
