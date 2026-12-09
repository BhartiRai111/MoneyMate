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
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    const [year, month] = period.split('-').map(Number)
    setLoading(true)
    setError('')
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
        </>
      )}
    </div>
  )
}
