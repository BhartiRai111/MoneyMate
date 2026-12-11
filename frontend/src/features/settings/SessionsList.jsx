import { useCallback, useEffect, useState } from 'react'
import { Monitor } from 'lucide-react'
import Spinner from '@/components/common/Spinner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { userService } from '@/services/userService'
import { getErrorMessage } from '@/utils/errors'
import { formatDateTime } from '@/utils/time'

// "Mozilla/5.0 (Windows NT 10.0 ...) Chrome/120 ..." -> "Chrome on Windows"
function describeDevice(userAgent) {
  if (!userAgent) return 'Unknown device'
  const browser = /Edg\//.test(userAgent) ? 'Edge' : /Chrome\//.test(userAgent) ? 'Chrome' : /Firefox\//.test(userAgent) ? 'Firefox' : /Safari\//.test(userAgent) ? 'Safari' : 'Browser'
  const os = /Windows/.test(userAgent) ? 'Windows' : /Android/.test(userAgent) ? 'Android' : /iPhone|iPad/.test(userAgent) ? 'iOS' : /Mac OS/.test(userAgent) ? 'macOS' : /Linux/.test(userAgent) ? 'Linux' : ''
  return os ? `${browser} on ${os}` : browser
}

export default function SessionsList() {
  const [sessions, setSessions] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    try {
      setSessions(await userService.getSessions())
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const run = async (action) => {
    setBusy(true)
    setError('')
    try {
      await action()
      await load()
    } catch (err) {
      setError(getErrorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  const others = sessions?.filter((s) => !s.current).length ?? 0

  return (
    <Card>
      <CardHeader>
        <CardTitle>Active sessions</CardTitle>
        <CardDescription>Devices where you are logged in. Log out any you do not recognise.</CardDescription>
      </CardHeader>
      <CardContent className="space-y-3">
        {error && <Alert variant="destructive">{error}</Alert>}
        {sessions === null && !error && <Spinner />}

        {sessions?.map((s) => (
          <div key={s.id} className="flex items-center justify-between gap-3 rounded-2xl border-2 p-3">
            <div className="flex min-w-0 items-center gap-3">
              <Monitor className="size-5 shrink-0 text-muted-foreground" />
              <div className="min-w-0">
                <p className="truncate text-sm font-medium">
                  {describeDevice(s.userAgent)}
                  {s.current && <span className="ml-2 rounded-full bg-income/15 px-2 py-0.5 text-xs text-income">This device</span>}
                </p>
                <p className="truncate text-xs text-muted-foreground">
                  {s.ipAddress || 'Unknown IP'} · last active {formatDateTime(s.lastUsedAt)}
                </p>
              </div>
            </div>
            {!s.current && (
              <Button size="sm" variant="outline" disabled={busy} onClick={() => run(() => userService.revokeSession(s.id))}>
                Log out
              </Button>
            )}
          </div>
        ))}

        {others > 0 && (
          <Button variant="destructive" size="sm" disabled={busy} onClick={() => run(userService.revokeOtherSessions)}>
            Log out all other devices
          </Button>
        )}
      </CardContent>
    </Card>
  )
}
