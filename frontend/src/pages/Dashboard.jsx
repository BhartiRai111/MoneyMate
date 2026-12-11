import { ArrowDownCircle, ArrowUpCircle, PiggyBank, Wallet } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { useAuth } from '@/context/AuthContext'
import StatCard from '@/features/dashboard/StatCard'
import { dashboardService } from '@/services/dashboardService'
import { goalService } from '@/services/goalService'
import { recurringService } from '@/services/recurringService'
import { categoryIcon } from '@/utils/categoryIcons'
import { getErrorMessage } from '@/utils/errors'
import { formatMoney, monthLabel } from '@/utils/format'

const FALLBACK_COLORS = ['#6366f1', '#f59e0b', '#10b981', '#ef4444', '#06b6d4', '#8b5cf6', '#ec4899', '#84cc16']

const currentMonth = () => new Date().toLocaleDateString('en-CA').slice(0, 7) // yyyy-mm

export default function Dashboard() {
  const { user } = useAuth()
  const firstName = user?.fullName?.split(' ')[0]
  const [period, setPeriod] = useState(currentMonth())
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    const [year, month] = period.split('-').map(Number)
    setLoading(true)
    setError('')
    Promise.all([
      dashboardService.summary({ month, year }),
      dashboardService.trends(6),
      dashboardService.categoryBreakdown({ month, year }),
      dashboardService.recent(5),
      recurringService.upcoming(30),
      goalService.list(),
    ])
      .then(([summary, trends, breakdown, recent, upcoming, goals]) => {
        if (active) setData({ summary, trends, breakdown, recent, upcoming, goals: goals.filter((g) => g.status === 'ACTIVE') })
      })
      .catch((err) => {
        if (active) setError(getErrorMessage(err))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [period])

  const base = data?.summary.baseCurrency ?? user?.baseCurrency
  const money = (value) => (data ? formatMoney(value, base) : '—')
  const summary = data?.summary

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold">Hi{firstName ? `, ${firstName}` : ''} 👋</h1>
          <p className="text-sm text-muted-foreground">Your money at a glance. Amounts are shown in {base} (approx., at current rates).</p>
        </div>
        <Input aria-label="Month" type="month" className="w-44" value={period} onChange={(e) => e.target.value && setPeriod(e.target.value)} />
      </div>

      {error && <Alert variant="destructive">{error}</Alert>}
      {loading && !data && <Spinner />}

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Income" icon={ArrowUpCircle} color="green" value={summary ? money(summary.income) : '—'} />
        <StatCard label="Expenses" icon={ArrowDownCircle} color="red" value={summary ? money(summary.expense) : '—'} />
        <StatCard label="Balance" icon={Wallet} color="yellow" value={summary ? money(summary.balance) : '—'} />
        <StatCard
          label="Savings rate"
          icon={PiggyBank}
          color="blue"
          value={summary ? (summary.savingsRate == null ? '—' : `${summary.savingsRate}%`) : '—'}
        />
      </div>
      {summary && Number(summary.saved) !== 0 && (
        <p className="text-sm text-muted-foreground">Moved to savings goals this month: {money(summary.saved)}</p>
      )}

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Income vs expenses</CardTitle>
            <CardDescription>Last 6 months</CardDescription>
          </CardHeader>
          <CardContent>
            {data && (
              <div className="h-56">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={data.trends.map((t) => ({ name: monthLabel(t.year, t.month), Income: Number(t.income), Expenses: Number(t.expense) }))}>
                    <CartesianGrid strokeDasharray="3 3" vertical={false} />
                    <XAxis dataKey="name" tickLine={false} axisLine={false} fontSize={12} />
                    <YAxis tickLine={false} axisLine={false} fontSize={12} width={56} />
                    <Tooltip contentStyle={{ background: 'var(--card)', border: '2px solid var(--border)', borderRadius: 12 }} labelStyle={{ color: 'var(--foreground)' }} formatter={(v) => formatMoney(v, base)} />
                    <Legend />
                    <Bar dataKey="Income" fill="var(--income)" radius={[3, 3, 0, 0]} />
                    <Bar dataKey="Expenses" fill="var(--expense)" radius={[3, 3, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Spending by category</CardTitle>
            <CardDescription>Selected month</CardDescription>
          </CardHeader>
          <CardContent>
            {data && data.breakdown.length === 0 && (
              <div className="flex h-56 items-center justify-center text-sm text-muted-foreground">No expenses this month</div>
            )}
            {data && data.breakdown.length > 0 && (
              <div className="h-56">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie data={data.breakdown.map((c) => ({ name: c.name, value: Number(c.amount) }))} dataKey="value" nameKey="name" innerRadius={45} outerRadius={80}>
                      {data.breakdown.map((c, i) => (
                        <Cell key={c.categoryId} fill={c.color || FALLBACK_COLORS[i % FALLBACK_COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip contentStyle={{ background: 'var(--card)', border: '2px solid var(--border)', borderRadius: 12 }} labelStyle={{ color: 'var(--foreground)' }} formatter={(v) => formatMoney(v, base)} />
                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            )}
          </CardContent>
        </Card>
      </div>

      {data && data.goals.length > 0 && (
        <Card>
          <CardHeader>
            <CardTitle>Savings goals</CardTitle>
          </CardHeader>
          <CardContent className="space-y-3">
            {data.goals.slice(0, 3).map((g) => (
              <div key={g.id} className="space-y-1">
                <div className="flex justify-between text-sm">
                  <span className="font-medium">{g.name}</span>
                  <span className="text-muted-foreground">
                    {money(g.savedAmount)} of {money(g.targetAmount)} · {g.progressPercent}%
                  </span>
                </div>
                <div className="h-2 overflow-hidden rounded-full bg-muted">
                  <div className="h-full" style={{ width: `${Math.min(Number(g.progressPercent), 100)}%`, backgroundColor: g.color || 'var(--income)' }} />
                </div>
              </div>
            ))}
          </CardContent>
        </Card>
      )}

      <Card>
        <CardHeader>
          <CardTitle>Upcoming bills and income</CardTitle>
          <CardDescription>Next 30 days</CardDescription>
        </CardHeader>
        <CardContent>
          {data && data.upcoming.length === 0 && <p className="text-sm text-muted-foreground">Nothing due. Add recurring rules to see them here.</p>}
          {data && data.upcoming.length > 0 && (
            <ul className="divide-y">
              {data.upcoming.slice(0, 6).map((u) => (
                <li key={`${u.ruleId}-${u.dueDate}`} className="flex items-center justify-between gap-3 px-3 py-2">
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium">{u.description || u.categoryName}</p>
                    <p className="text-xs text-muted-foreground">
                      {u.dueDate}
                      {u.mode === 'REMIND_ONLY' ? ' · reminder' : ' · automatic'}
                    </p>
                  </div>
                  <span className={u.type === 'INCOME' ? 'text-income' : 'text-expense'}>
                    {u.amount == null ? 'Varies' : formatMoney(u.amount, u.currencyCode)}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Recent transactions</CardTitle>
        </CardHeader>
        <CardContent>
          {data && data.recent.length === 0 && <p className="text-sm text-muted-foreground">No transactions yet.</p>}
          {data && data.recent.length > 0 && (
            <ul className="divide-y">
              {data.recent.map((t) => {
                const Icon = categoryIcon(t.category.name)
                return (
                  <li key={t.id} className="flex items-center gap-3 py-3">
                    <span className="flex size-9 shrink-0 items-center justify-center rounded-xl bg-muted">
                      <Icon className="size-4 text-muted-foreground" />
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-medium">{t.description || t.category.name}</p>
                      <p className="text-xs text-muted-foreground">
                        {t.transactionDate} · {t.category.name}
                      </p>
                    </div>
                    <span className={t.type === 'INCOME' ? 'font-semibold text-income' : 'font-semibold text-expense'}>
                      {t.type === 'INCOME' ? '+' : '-'} {formatMoney(t.amount, t.currencyCode)}
                    </span>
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
