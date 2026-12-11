import { useCallback, useEffect, useState } from 'react'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { useAuth } from '@/context/AuthContext'
import GoalForm from '@/features/goals/GoalForm'
import MoveMoneyForm from '@/features/goals/MoveMoneyForm'
import { goalService } from '@/services/goalService'
import { getErrorMessage } from '@/utils/errors'
import { formatMoney } from '@/utils/format'

export default function Goals() {
  const { user } = useAuth()
  const [goals, setGoals] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [editor, setEditor] = useState(null) // null = closed, {} = new, goal = edit
  const [move, setMove] = useState(null) // { goal, mode }
  const [tab, setTab] = useState('ACTIVE')

  const load = useCallback(async () => {
    setError('')
    try {
      setGoals(await goalService.list())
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
    setMove(null)
    load()
  }

  const handleDelete = (g) => {
    if (!window.confirm(`Delete the goal "${g.name}"?`)) return
    act(() => goalService.remove(g.id))()
  }

  const money = (v) => formatMoney(v, user.baseCurrency)
  const shown = goals.filter((g) => g.status === tab)

  return (
    <div className="space-y-4">
      <div className="flex items-start justify-between gap-2">
        <div>
          <h1 className="text-2xl font-semibold">Savings goals</h1>
          <p className="text-sm text-muted-foreground">Put money aside for something. Amounts are in {user.baseCurrency}.</p>
        </div>
        <Button
          onClick={() => {
            setMove(null)
            setEditor({})
          }}
        >
          Add goal
        </Button>
      </div>

      {editor && <GoalForm key={editor.id ?? 'new'} goal={editor.id ? editor : null} onSaved={handleSaved} onCancel={() => setEditor(null)} />}
      {move && <MoveMoneyForm key={`${move.goal.id}-${move.mode}`} goal={move.goal} mode={move.mode} onSaved={handleSaved} onCancel={() => setMove(null)} />}
      {error && <Alert variant="destructive">{error}</Alert>}

      <div className="flex gap-2">
        {[['ACTIVE', 'Active'], ['COMPLETED', 'Completed'], ['ARCHIVED', 'Archived']].map(([id, label]) => (
          <Button key={id} size="sm" variant={tab === id ? 'default' : 'outline'} onClick={() => setTab(id)}>
            {label}
          </Button>
        ))}
      </div>

      {loading ? (
        <Spinner />
      ) : shown.length === 0 ? (
        <Card>
          <CardContent>
            <p className="text-sm text-muted-foreground">{goals.length === 0 ? 'No goals yet.' : 'No goals in this tab.'}</p>
          </CardContent>
        </Card>
      ) : (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {shown.map((g) => {
            const archived = g.status === 'ARCHIVED'
            return (
              <Card key={g.id} className={archived ? 'opacity-70' : ''}>
                <CardContent className="space-y-4">
                  <div className="flex items-center gap-4">
                    <div
                      className="flex size-20 shrink-0 items-center justify-center rounded-full"
                      style={{ background: `conic-gradient(${g.color || 'var(--income)'} ${Math.min(Number(g.progressPercent), 100)}%, var(--muted) 0)` }}
                    >
                      <span className="flex size-14 items-center justify-center rounded-full bg-card text-sm font-semibold">{g.progressPercent}%</span>
                    </div>
                    <div className="min-w-0">
                      <p className="truncate font-semibold">{g.name}</p>
                      <p className="text-sm text-muted-foreground">
                        {money(g.savedAmount)} of {money(g.targetAmount)}
                      </p>
                      <p className="text-xs text-muted-foreground">
                        {g.status === 'COMPLETED' ? 'Goal reached 🎉' : archived ? 'Archived' : g.targetDate ? `By ${g.targetDate}` : 'No target date'}
                        {g.monthlyNeeded != null && ` · ${money(g.monthlyNeeded)} a month`}
                      </p>
                    </div>
                  </div>
                  {!archived && (
                    <div className="flex gap-2">
                      <Button className="flex-1" onClick={() => { setEditor(null); setMove({ goal: g, mode: 'deposit' }) }}>
                        Add money
                      </Button>
                      <Button className="flex-1" variant="outline" onClick={() => { setEditor(null); setMove({ goal: g, mode: 'withdraw' }) }}>
                        Take out
                      </Button>
                    </div>
                  )}
                  <div className="flex flex-wrap gap-2">
                    {!archived && (
                      <Button size="sm" variant="ghost" onClick={() => { setMove(null); setEditor(g) }}>
                        Edit
                      </Button>
                    )}
                    <Button size="sm" variant="ghost" onClick={act(() => (archived ? goalService.restore(g.id) : goalService.archive(g.id)))}>
                      {archived ? 'Restore' : 'Archive'}
                    </Button>
                    <Button size="sm" variant="ghost" onClick={() => handleDelete(g)}>
                      Delete
                    </Button>
                  </div>
                </CardContent>
              </Card>
            )
          })}
        </div>
      )}
    </div>
  )
}
