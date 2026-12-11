import { useEffect, useState } from 'react'
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { reportService } from '@/services/reportService'
import { getErrorMessage } from '@/utils/errors'
import { formatMoney, monthLabel } from '@/utils/format'

export default function YearlyReport() {
  const [year, setYear] = useState(new Date().getFullYear())
  const [report, setReport] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    reportService
      .yearly(year)
      .then((data) => active && setReport(data))
      .catch((err) => active && setError(getErrorMessage(err)))
      .finally(() => active && setLoading(false))
    return () => {
      active = false
    }
  }, [year])

  const money = (v) => formatMoney(v, report.baseCurrency)

  return (
    <div className="space-y-4">
      <Input aria-label="Year" type="number" min="2000" max="2100" className="w-32" value={year} onChange={(e) => e.target.value && setYear(Number(e.target.value))} />
      {error && <Alert variant="destructive">{error}</Alert>}
      {loading && !report && <Spinner />}
      {report && (
        <>
          <Card>
            <CardHeader>
              <CardTitle>
                {report.year} ({report.baseCurrency}, approx., at current rates)
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-4">
              <p className="text-sm">
                Income <span className="font-semibold text-income">{money(report.totalIncome)}</span> · Expenses{' '}
                <span className="font-semibold text-expense">{money(report.totalExpense)}</span> · Savings rate{' '}
                <span className="font-semibold">{report.savingsRate == null ? '—' : `${report.savingsRate}%`}</span>
              </p>
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={report.months.map((m) => ({ name: monthLabel(m.year, m.month), Income: Number(m.income), Expenses: Number(m.expense) }))}>
                    <CartesianGrid strokeDasharray="3 3" vertical={false} />
                    <XAxis dataKey="name" tickLine={false} axisLine={false} fontSize={12} />
                    <YAxis tickLine={false} axisLine={false} fontSize={12} width={56} />
                    <Tooltip contentStyle={{ background: 'var(--card)', border: '2px solid var(--border)', borderRadius: 12 }} labelStyle={{ color: 'var(--foreground)' }} formatter={(v) => formatMoney(v, report.baseCurrency)} />
                    <Legend />
                    <Bar dataKey="Income" fill="var(--income)" radius={[3, 3, 0, 0]} />
                    <Bar dataKey="Expenses" fill="var(--expense)" radius={[3, 3, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </CardContent>
          </Card>
          <ul className="divide-y overflow-hidden rounded-2xl border-2 bg-card text-sm">
            {report.months.map((m) => (
              <li key={m.month} className="flex items-center justify-between gap-3 px-3 py-2">
                <span>{monthLabel(m.year, m.month)}</span>
                <span className="flex gap-4">
                  <span className="text-income">{money(m.income)}</span>
                  <span className="text-expense">{money(m.expense)}</span>
                  <span className="w-28 text-right font-medium">{money(Number(m.income) - Number(m.expense))}</span>
                </span>
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  )
}
