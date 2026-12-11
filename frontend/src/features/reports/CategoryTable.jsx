import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { formatMoney } from '@/utils/format'

const FALLBACK_COLORS = ['#6366f1', '#f59e0b', '#10b981', '#ef4444', '#06b6d4', '#8b5cf6', '#ec4899', '#84cc16']

export default function CategoryTable({ title, items, currency }) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>{title}</CardTitle>
      </CardHeader>
      <CardContent>
        {items.length === 0 ? (
          <p className="text-sm text-muted-foreground">No data for this month.</p>
        ) : (
          <ul className="space-y-3">
            {items.map((c, i) => (
              <li key={c.categoryId} className="space-y-1.5 text-sm">
                <div className="flex items-center justify-between gap-3">
                  <span>{c.name}</span>
                  <span>
                    {formatMoney(c.amount, currency)} <span className="text-xs text-muted-foreground">({c.percent}%)</span>
                  </span>
                </div>
                <div className="h-2 overflow-hidden rounded-full bg-muted">
                  <div className="h-full rounded-full" style={{ width: `${Math.min(Number(c.percent), 100)}%`, backgroundColor: c.color || FALLBACK_COLORS[i % FALLBACK_COLORS.length] }} />
                </div>
              </li>
            ))}
          </ul>
        )}
      </CardContent>
    </Card>
  )
}
