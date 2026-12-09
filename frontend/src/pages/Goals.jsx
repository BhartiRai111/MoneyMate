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

      {loading ? (
        <Spinner />
      ) : goals.length === 0 ? (
        <Card>
          <CardContent>
            <p className="text-sm text-muted-foreground">No goals yet.</p>
          </CardContent>
        </Card>
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {goals.map((g) => {
            const archived = g.status === 'ARCHIVED'
            return (
              <Card key={g.id} className={archived ? 'opacity-70' : ''}>
                <CardContent className="space-y-3">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <p className="font-medium">{g.name}</p>
                      <p className="text-xs text-muted-foreground">
                        {g.status === 'COMPLETED' ? 'Goal reached 🎉' : archived ? 'Archived' : g.targetDate ? `By ${g.targetDate}` : 'No target date'}
                      </p>
                    </div>
                    <span className="text-sm font-semibold">{g.progressPercent}%</span>
                  </div>
                  <div className="h-2 overflow-hidden rounded-full bg-muted">
                    <div className="h-full" style={{ width: `${Math.min(Number(g.progressPercent), 100)}%`, backgroundColor: g.color || 'var(--primary)' }} />
                  </div>
                  <p className="text-sm text-muted-foreground">
                    {money(g.savedAmount)} of {money(g.targetAmount)}
                    {g.monthlyNeeded != null && ` · ${money(g.monthlyNeeded)} a month to reach it`}
                  </p>
                  <div className="flex flex-wrap gap-2">
                    {!archived && (
                      <>
                        <Button size="sm" onClick={() => { setEditor(null); setMove({ goal: g, mode: 'deposit' }) }}>
                          Add money
                        </Button>
                        <Button size="sm" variant="outline" onClick={() => { setEditor(null); setMove({ goal: g, mode: 'withdraw' }) }}>
                          Take out
                        </Button>
                        <Button size="sm" variant="outline" onClick={() => { setMove(null); setEditor(g) }}>
                          Edit
                        </Button>
                      </>
                    )}
                    <Button size="sm" variant="outline" onClick={act(() => (archived ? goalService.restore(g.id) : goalService.archive(g.id)))}>
                      {archived ? 'Restore' : 'Archive'}
                    </Button>
                    <Button size="sm" variant="outline" onClick={() => handleDelete(g)}>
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
