import { Card, CardContent } from '@/components/ui/card'
import { cn } from '@/lib/utils'

const BACKGROUND = { green: 'bg-tone-green', red: 'bg-tone-red', blue: 'bg-tone-blue', yellow: 'bg-tone-yellow' }

export default function StatCard({ label, value = '—', icon: Icon, color }) {
  return (
    <Card className={cn('border-0', BACKGROUND[color])}>
      <CardContent className="flex items-center justify-between">
        <div>
          <p className="text-sm text-foreground/70">{label}</p>
          <p className="mt-1 text-2xl font-semibold">{value}</p>
        </div>
        {Icon && (
          <span className="rounded-full bg-background/60 p-2.5">
            <Icon className="size-5 text-foreground/70" />
          </span>
        )}
      </CardContent>
    </Card>
  )
}
