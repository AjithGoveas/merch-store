import type { HTMLAttributes } from 'react'
import { cva, type VariantProps } from 'class-variance-authority'
import { cn } from '../../lib/utils'

const badgeVariants = cva(
  'inline-flex items-center gap-1.5 rounded-md border px-2 py-1 font-mono text-[10px] font-semibold tracking-[0.1em] whitespace-nowrap uppercase',
  {
    variants: {
      variant: {
        neutral: 'border-ink-600 bg-ink-900/70 text-mist-300',
        outline: 'border-ink-600 bg-transparent text-mist-300',
        inbound: 'border-teal-400/25 bg-teal-400/10 text-teal-400',
        outbound: 'border-rose-400/25 bg-rose-400/10 text-rose-400',
        adjustment: 'border-violet-400/25 bg-violet-400/10 text-violet-400',
        'low-stock': 'border-amber-400/25 bg-amber-400/10 text-amber-400',
        healthy: 'border-teal-400/25 bg-teal-400/10 text-teal-400',
        active: 'border-teal-400/25 bg-teal-400/10 text-teal-400',
        inactive: 'border-ink-500 bg-ink-700/60 text-mist-500',
      },
    },
    defaultVariants: {
      variant: 'neutral',
    },
  },
)

export interface BadgeProps
  extends HTMLAttributes<HTMLSpanElement>,
    VariantProps<typeof badgeVariants> {}

export function Badge({ className, variant, ...props }: BadgeProps) {
  return <span className={cn(badgeVariants({ variant }), className)} {...props} />
}

export function StatusDot() {
  return <span className="h-1.5 w-1.5 rounded-full bg-current" aria-hidden="true" />
}

export { badgeVariants }
