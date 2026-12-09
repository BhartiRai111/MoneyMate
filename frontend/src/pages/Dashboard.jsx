import { ArrowDownCircle, ArrowUpCircle, PiggyBank, Wallet } from 'lucide-react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { useAuth } from '@/context/AuthContext'
import StatCard from '@/features/dashboard/StatCard'

// Layout only. Real numbers and charts arrive in Phase 6 (they need transactions first).
export default function Dashboard() {
  const { user } = useAuth()
  const firstName = user?.fullName?.split(' ')[0]

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold">Hi{firstName ? `, ${firstName}` : ''} 👋</h1>
        <p className="text-sm text-muted-foreground">Your money at a glance. Amounts are shown in {user?.baseCurrency}.</p>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Income" icon={ArrowUpCircle} tone="income" />
        <StatCard label="Expenses" icon={ArrowDownCircle} tone="expense" />
        <StatCard label="Balance" icon={Wallet} />
        <StatCard label="Savings rate" icon={PiggyBank} />
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Income vs expenses</CardTitle>
            <CardDescription>Monthly chart – Phase 6</CardDescription>
          </CardHeader>
          <CardContent>
            <div className="flex h-48 items-center justify-center rounded-md border border-dashed text-sm text-muted-foreground">Chart placeholder</div>
          </CardContent>
        </Card>
        <Card>
          <CardHeader>
            <CardTitle>Spending by category</CardTitle>
            <CardDescription>Breakdown – Phase 6</CardDescription>
          </CardHeader>
          <CardContent>
            <div className="flex h-48 items-center justify-center rounded-md border border-dashed text-sm text-muted-foreground">Chart placeholder</div>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Recent transactions</CardTitle>
          <CardDescription>Your latest activity will appear here – Phase 5</CardDescription>
        </CardHeader>
        <CardContent>
          <div className="flex h-24 items-center justify-center rounded-md border border-dashed text-sm text-muted-foreground">No transactions yet</div>
        </CardContent>
      </Card>
    </div>
  )
}
