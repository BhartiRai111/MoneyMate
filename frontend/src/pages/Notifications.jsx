import { Bell } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { notificationService } from '@/services/notificationService'
import { getErrorMessage } from '@/utils/errors'

export default function Notifications() {
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [tab, setTab] = useState('all')

  const load = useCallback(async () => {
    setError('')
    try {
      setItems(await notificationService.list())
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

  return (
    <div className="space-y-4">
      <div className="flex items-start justify-between gap-2">
        <div>
          <h1 className="text-2xl font-semibold">Notifications</h1>
          <p className="text-sm text-muted-foreground">Budget alerts, bill reminders and recurring transactions.</p>
        </div>
        <Button variant="outline" size="sm" onClick={act(() => notificationService.markAllRead())}>
          Mark all as read
        </Button>
      </div>

      <div className="flex gap-2">
        {[['all', 'All'], ['unread', 'Unread']].map(([id, label]) => (
          <Button key={id} size="sm" variant={tab === id ? 'default' : 'outline'} onClick={() => setTab(id)}>
            {label}
          </Button>
        ))}
      </div>

      {error && <Alert variant="destructive">{error}</Alert>}

      <Card>
        <CardContent>
          {loading ? (
            <Spinner />
          ) : items.filter((n) => tab === 'all' || !n.isRead).length === 0 ? (
            <p className="text-sm text-muted-foreground">Nothing here yet.</p>
          ) : (
            <ul className="divide-y">
              {items
                .filter((n) => tab === 'all' || !n.isRead)
                .map((n) => (
                  <li key={n.id} className="flex items-start gap-3 py-3">
                    <span className={n.isRead ? 'mt-3 size-2 shrink-0' : 'mt-3 size-2 shrink-0 rounded-full bg-destructive'} />
                    <span className="flex size-9 shrink-0 items-center justify-center rounded-xl bg-muted">
                      <Bell className="size-4 text-muted-foreground" />
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className={n.isRead ? 'text-sm' : 'text-sm font-semibold'}>{n.title}</p>
                      <p className="text-sm text-muted-foreground">{n.message}</p>
                      <p className="mt-1 text-xs text-muted-foreground">{new Date(n.createdAt).toLocaleString()}</p>
                    </div>
                    {!n.isRead && (
                      <Button size="sm" variant="outline" onClick={act(() => notificationService.markRead(n.id))}>
                        Mark read
                      </Button>
                    )}
                  </li>
                ))}
            </ul>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
