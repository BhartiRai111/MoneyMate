import { useEffect, useState } from 'react'
import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import StatCard from '@/features/dashboard/StatCard'
import { reportService } from '@/services/reportService'
import { getErrorMessage } from '@/utils/errors'
import { formatMoney } from '@/utils/format'
import CategoryTable from './CategoryTable'

const FALLBACK_COLORS = ['#6366f1', '#f59e0b', '#10b981', '#ef4444', '#06b6d4', '#8b5cf6', '#ec4899', '#84cc16']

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
          <p className="text-sm text-muted-foreground">Amounts in {s.baseCurrency} (approx., at current rates).</p>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
            <StatCard label="Income" color="green" value={money(s.income)} />
            <StatCard label="Expenses" color="red" value={money(s.expense)} />
            <StatCard label="Moved to savings" color="blue" value={money(s.saved)} />
            <StatCard label="Balance" color="yellow" value={money(s.balance)} />
            <StatCard label="Savings rate" value={s.savingsRate == null ? '—' : `${s.savingsRate}%`} />
          </div>
          <div className="grid gap-4 lg:grid-cols-2">
            <Card>
              <CardHeader>
                <CardTitle>Spending by category</CardTitle>
              </CardHeader>
              <CardContent>
                {report.expenseByCategory.length === 0 ? (
                  <p className="text-sm text-muted-foreground">No data for this month.</p>
                ) : (
                  <div className="flex flex-wrap items-center gap-6">
                    <div className="h-44 w-44">
                      <ResponsiveContainer width="100%" height="100%">
                        <PieChart>
                          <Pie data={report.expenseByCategory.map((c) => ({ name: c.name, value: Number(c.amount) }))} dataKey="value" nameKey="name" innerRadius={45} outerRadius={80} stroke="none">
                            {report.expenseByCategory.map((c, i) => (
                              <Cell key={c.categoryId} fill={c.color || FALLBACK_COLORS[i % FALLBACK_COLORS.length]} />
                            ))}
                          </Pie>
                          <Tooltip contentStyle={{ background: 'var(--card)', border: '2px solid var(--border)', borderRadius: 12 }} labelStyle={{ color: 'var(--foreground)' }} formatter={(v) => money(v)} />
                        </PieChart>
                      </ResponsiveContainer>
                    </div>
                    <ul className="space-y-1.5 text-sm">
                      {report.expenseByCategory.map((c, i) => (
                        <li key={c.categoryId} className="flex items-center gap-2">
                          <span className="h-3 w-3 rounded-full" style={{ backgroundColor: c.color || FALLBACK_COLORS[i % FALLBACK_COLORS.length] }} />
                          {c.name} <span className="text-muted-foreground">{c.percent}%</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                )}
              </CardContent>
            </Card>
            <CategoryTable title="Top expense categories" items={report.expenseByCategory} currency={s.baseCurrency} />
          </div>
          <CategoryTable title="Income by category" items={report.incomeByCategory} currency={s.baseCurrency} />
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
