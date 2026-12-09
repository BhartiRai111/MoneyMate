import { useEffect, useState } from 'react'

/** Seconds left until `untilMs` (a timestamp in ms). Returns 0 when there is no target or it has passed. */
export default function useCountdown(untilMs) {
  const [now, setNow] = useState(() => Date.now())

  useEffect(() => {
    if (!untilMs) return undefined
    const tick = () => setNow(Date.now())
    tick()
    const id = setInterval(tick, 500)
    return () => clearInterval(id)
  }, [untilMs])

  if (!untilMs) return 0
  return Math.max(0, Math.ceil((untilMs - now) / 1000))
}
