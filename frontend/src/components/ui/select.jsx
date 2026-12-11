import { Check, ChevronDown } from 'lucide-react'
import { Children, isValidElement, useEffect, useRef, useState } from 'react'
import { cn } from '@/lib/utils'

/**
 * Drop-in replacement for the native <select>: same <option value> children, same onChange(e) with e.target.value.
 * An <option> may also take an `icon` (a lucide component) that is shown in the list and in the closed field.
 */
function Select({ id, value, onChange, disabled, className, children, ...props }) {
  const [open, setOpen] = useState(false)
  const [active, setActive] = useState(0)
  const ref = useRef(null)

  const options = Children.toArray(children)
    .filter(isValidElement)
    .map((o) => ({ value: String(o.props.value ?? ''), label: o.props.children, icon: o.props.icon }))
  const selectedIndex = options.findIndex((o) => o.value === String(value ?? ''))
  const selected = options[selectedIndex]

  useEffect(() => {
    if (!open) return
    const close = (e) => {
      if (!ref.current?.contains(e.target)) setOpen(false)
    }
    document.addEventListener('mousedown', close)
    return () => document.removeEventListener('mousedown', close)
  }, [open])

  const openList = () => {
    setActive(Math.max(selectedIndex, 0))
    setOpen(true)
  }

  const choose = (option) => {
    onChange({ target: { value: option.value } })
    setOpen(false)
  }

  const handleKeyDown = (e) => {
    if (e.key === 'Escape' || e.key === 'Tab') {
      setOpen(false)
    } else if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      e.preventDefault()
      if (!open) return openList()
      const step = e.key === 'ArrowDown' ? 1 : -1
      setActive((a) => (a + step + options.length) % options.length)
    } else if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault()
      if (!open) return openList()
      if (options[active]) choose(options[active])
    }
  }

  const SelectedIcon = selected?.icon

  return (
    <div ref={ref} className="relative w-full">
      <button
        id={id}
        type="button"
        role="combobox"
        aria-expanded={open}
        aria-haspopup="listbox"
        disabled={disabled}
        onClick={() => (open ? setOpen(false) : openList())}
        onKeyDown={handleKeyDown}
        className={cn(
          'flex h-9 w-full items-center gap-2 rounded-xl border-2 border-input bg-background px-3 text-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:cursor-not-allowed disabled:opacity-50',
          className,
        )}
        {...props}
      >
        {SelectedIcon && <SelectedIcon className="size-4 shrink-0 text-muted-foreground" />}
        <span className={cn('flex-1 truncate text-left', !selected?.value && 'text-muted-foreground')}>{selected?.label}</span>
        <ChevronDown className="size-4 shrink-0 text-muted-foreground" />
      </button>

      {open && (
        <ul role="listbox" className="absolute z-50 mt-1 max-h-60 w-full overflow-auto rounded-xl border-2 bg-popover p-1.5 text-popover-foreground shadow-lg">
          {options.map((o, i) => {
            const Icon = o.icon
            return (
              <li
                key={o.value}
                role="option"
                aria-selected={i === selectedIndex}
                onMouseEnter={() => setActive(i)}
                onClick={() => choose(o)}
                className={cn('flex cursor-pointer items-center gap-2 rounded-lg px-2 py-1.5 text-sm', i === active && 'bg-accent text-accent-foreground')}
              >
                {Icon && <Icon className="size-4 shrink-0 text-muted-foreground" />}
                <span className="flex-1 truncate">{o.label}</span>
                {i === selectedIndex && <Check className="size-4 shrink-0 text-primary" />}
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}

export { Select }
