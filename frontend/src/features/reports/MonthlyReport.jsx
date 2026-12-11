import { useEffect, useState } from 'react'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { reportService } from '@/services/reportService'
import { getErrorMessage } from '@/utils/errors'
import { formatMoney } from '@/utils/format'
import CategoryTable from './CategoryTable'

const currentMonth = () => new Date().toLocaleDateString('en-CA').slice(0, 7) // yyyy-mm

export default function MonthlyReport() {
  const [period, setPeriod] = useState(currentMonth())
  const [report, setReport] = useState(null)
  const [tagTotals, setTagTotals] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    const [year, month] = period.split('-').map(Number)
    setLoading(true)
    setError('')
    const from = `${period}-01`
    const to = new Date(year, month, 0).toLocaleDateString('en-CA') // last day of the month
    reportService.tags(from, to).then((data) => active && setTagTotals(data)).catch(() => {})
    reportService
      .monthly({ month, year })
      .then((data) => active && setReport(data))
      .catch((err) => active && setError(getErrorMessage(err)))
      .finally(() => active && setLoading(false))
    return () => {
      active = false
    }
  }, [period])

  const s = report?.summary
  const money = (v) => formatMoney(v, s.baseCurrency)

  return (
    <div className="space-y-4">
      <Input aria-label="Month" type="month" className="w-44" value={period} onChange={(e) => e.target.value && setPeriod(e.target.value)} />
      {error && <Alert variant="destructive">{error}</Alert>}
      {loading && !report && <Spinner />}
      {s && (
        <>
          <Card>
            <CardHeader>
              <CardTitle>Summary ({s.baseCurrency}, approx., at current rates)</CardTitle>
            </CardHeader>
            <CardContent className="grid gap-3 text-sm sm:grid-cols-2 lg:grid-cols-5">
              <div><p className="text-muted-foreground">Income</p><p className="text-lg font-semibold text-income">{money(s.income)}</p></div>
              <div><p className="text-muted-foreground">Expenses</p><p className="text-lg font-semibold text-expense">{money(s.expense)}</p></div>
              <div><p className="text-muted-foreground">Moved to savings</p><p className="text-lg font-semibold">{money(s.saved)}</p></div>
              <div><p className="text-muted-foreground">Balance</p><p className="text-lg font-semibold">{money(s.balance)}</p></div>
              <div><p className="text-muted-foreground">Savings rate</p><p className="text-lg font-semibold">{s.savingsRate == null ? '—' : `${s.savingsRate}%`}</p></div>
            </CardContent>
          </Card>
          <div className="grid gap-4 lg:grid-cols-2">
            <CategoryTable title="Expenses by category" items={report.expenseByCategory} currency={s.baseCurrency} />
            <CategoryTable title="Income by category" items={report.incomeByCategory} currency={s.baseCurrency} />
          </div>
          {tagTotals.length > 0 && (
            <div>
              <h3 className="mb-2 text-sm font-semibold">Expenses by tag</h3>
              <ul className="divide-y overflow-hidden rounded-2xl border-2 bg-card">
                {tagTotals.map((t) => (
                  <li key={t.tagId} className="flex items-center justify-between gap-3 px-3 py-2 text-sm">
                    <span className="flex items-center gap-2">
                      <span className="h-3 w-3 rounded-full" style={{ backgroundColor: t.color || '#9ca3af' }} />#{t.name}
                    </span>
                    <span>{money(t.amount)}</span>
                  </li>
                ))}
              </ul>
              <p className="mt-1 text-xs text-muted-foreground">A transaction with several tags counts under each of them.</p>
            </div>
          )}
        </>
      )}
    </div>
  )
}
