import { formatMoney } from '@/utils/format'

export default function CategoryTable({ title, items, currency }) {
  return (
    <div>
      <h3 className="mb-2 text-sm font-semibold">{title}</h3>
      {items.length === 0 ? (
        <p className="text-sm text-muted-foreground">No data for this month.</p>
      ) : (
        <ul className="divide-y overflow-hidden rounded-2xl border-2 bg-card">
          {items.map((c) => (
            <li key={c.categoryId} className="flex items-center justify-between gap-3 px-3 py-2 text-sm">
              <span className="flex items-center gap-2">
                <span className="h-3 w-3 rounded-full" style={{ backgroundColor: c.color || '#9ca3af' }} />
                {c.name}
              </span>
              <span>
                {formatMoney(c.amount, currency)} <span className="text-xs text-muted-foreground">({c.percent}%)</span>
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
