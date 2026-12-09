import { Card, CardContent } from '@/components/ui/card'
import { cn } from '@/lib/utils'

export default function StatCard({ label, value = '—', icon: Icon, tone }) {
  return (
    <Card>
      <CardContent className="flex items-center justify-between">
        <div>
          <p className="text-sm text-muted-foreground">{label}</p>
          <p className={cn('mt-1 text-2xl font-semibold', tone === 'income' && 'text-income', tone === 'expense' && 'text-expense')}>{value}</p>
        </div>
        {Icon && (
          <span className="rounded-full bg-muted p-2.5">
            <Icon className="size-5 text-muted-foreground" />
          </span>
        )}
      </CardContent>
    </Card>
  )
}
