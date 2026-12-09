import { Monitor, Moon, Sun } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { useTheme } from '@/context/ThemeContext'

const NEXT = { light: 'dark', dark: 'system', system: 'light' }
const ICON = { light: Sun, dark: Moon, system: Monitor }

export default function ThemeToggle() {
  const { theme, setTheme } = useTheme()
  const Icon = ICON[theme]
  return (
    <Button variant="ghost" size="icon" onClick={() => setTheme(NEXT[theme])} title={`Theme: ${theme}`}>
      <Icon className="size-4" />
      <span className="sr-only">Change theme (current: {theme})</span>
    </Button>
  )
}
