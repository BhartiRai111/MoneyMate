import { useCallback, useEffect, useState } from 'react'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import PayForm from '@/features/recurring/PayForm'
import RecurringForm from '@/features/recurring/RecurringForm'
import { recurringService } from '@/services/recurringService'
import { categoryIcon } from '@/utils/categoryIcons'
import { getErrorMessage } from '@/utils/errors'
import { formatMoney } from '@/utils/format'

const UNIT = { DAILY: 'day', WEEKLY: 'week', MONTHLY: 'month', YEARLY: 'year' }

const describeRepeat = (r) =>
  r.intervalCount === 1 ? `Every ${UNIT[r.frequency]}` : `Every ${r.intervalCount} ${UNIT[r.frequency]}s`

export default function Recurring() {
  const [rules, setRules] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [editor, setEditor] = useState(null) // null = closed, {} = new, rule = edit
  const [paying, setPaying] = useState(null) // rule being paid

  const load = useCallback(async () => {
    setError('')
    try {
      setRules(await recurringService.list())
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const act = (action) => async () => {
    setError('')
    try {
      await action()
      await load()
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }

  const handleSaved = () => {
    setEditor(null)
    setPaying(null)
    load()
  }

  const handleDelete = (r) => {
    if (!window.confirm('Delete this rule? Transactions it already added are kept.')) return
    act(() => recurringService.remove(r.id))()
  }

  return (
    <div className="space-y-4">
      <div className="flex items-start justify-between gap-2">
        <div>
          <h1 className="text-2xl font-semibold">Recurring</h1>
          <p className="text-sm text-muted-foreground">Salary, rent, subscriptions and bills that repeat.</p>
        </div>
        <Button
          onClick={() => {
            setPaying(null)
            setEditor({})
          }}
        >
          Add rule
        </Button>
      </div>

      {editor && <RecurringForm key={editor.id ?? 'new'} rule={editor.id ? editor : null} onSaved={handleSaved} onCancel={() => setEditor(null)} />}
      {paying && <PayForm key={paying.id} rule={paying} onSaved={handleSaved} onCancel={() => setPaying(null)} />}

      {error && <Alert variant="destructive">{error}</Alert>}

      <Card>
        <CardContent>
          {loading ? (
            <Spinner />
          ) : rules.length === 0 ? (
            <p className="text-sm text-muted-foreground">No recurring rules yet.</p>
          ) : (
            <ul className="divide-y">
              {rules.map((r) => {
                const Icon = categoryIcon(r.category.name)
                return (
                <li key={r.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                  <div className="flex min-w-0 items-center gap-3">
                    <span className="flex size-9 shrink-0 items-center justify-center rounded-xl bg-muted">
                      <Icon className="size-4 text-muted-foreground" />
                    </span>
                    <div className="min-w-0">
                    <p className={r.isActive ? 'text-sm font-medium' : 'text-sm font-medium text-muted-foreground'}>
                      {r.description || r.category.name}
                      {!r.isActive && <span className="ml-2 text-xs">(paused or ended)</span>}
                    </p>
                    <p className="text-xs text-muted-foreground">
                      {describeRepeat(r)} · next {r.nextRunDate} · {r.mode === 'AUTO_ADD' ? 'adds automatically' : 'reminder only'} · {r.category.name}
                    </p>
                    </div>
                  </div>
                  <div className="flex items-center gap-2">
                    <span className="rounded-full bg-muted px-2.5 py-0.5 text-xs">{r.mode === 'AUTO_ADD' ? 'Auto' : 'Remind'}</span>
                    <span className={r.type === 'INCOME' ? 'text-income' : 'text-expense'}>
                      {r.amount == null ? 'Varies' : formatMoney(r.amount, r.currencyCode)}
                    </span>
                    {r.mode === 'REMIND_ONLY' && r.isActive && (
                      <Button
                        size="sm"
                        onClick={() => {
                          setEditor(null)
                          setPaying(r)
                        }}
                      >
                        Pay
                      </Button>
                    )}
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() => {
                        setPaying(null)
                        setEditor(r)
                      }}
                    >
                      Edit
                    </Button>
                    <Button size="sm" variant="outline" onClick={act(() => (r.isActive ? recurringService.pause(r.id) : recurringService.resume(r.id)))}>
                      {r.isActive ? 'Pause' : 'Resume'}
                    </Button>
                    <Button size="sm" variant="outline" onClick={() => handleDelete(r)}>
                      Delete
                    </Button>
                  </div>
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
