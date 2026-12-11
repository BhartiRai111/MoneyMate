import { cva } from 'class-variance-authority'
import { cn } from '@/lib/utils'

const alertVariants = cva('rounded-xl border-2 px-3 py-2 text-sm', {
  variants: {
    variant: {
      info: 'border-border bg-muted text-foreground',
      success: 'border-income/40 bg-income/10 text-foreground',
      destructive: 'border-destructive/40 bg-destructive/10 text-foreground',
    },
  },
  defaultVariants: { variant: 'info' },
})

function Alert({ className, variant, ...props }) {
  return <div role={variant === 'destructive' ? 'alert' : 'status'} className={cn(alertVariants({ variant }), className)} {...props} />
}

export { Alert }
