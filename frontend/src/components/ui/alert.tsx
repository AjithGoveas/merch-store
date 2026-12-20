import type { HTMLAttributes } from 'react'
import { cva, type VariantProps } from 'class-variance-authority'
import { cn } from '../../lib/utils'

const alertVariants = cva(
  'relative flex w-full items-start gap-3 rounded-xl border p-4 text-sm',
  {
    variants: {
      variant: {
        default: 'border-ink-600 bg-ink-900/70 text-mist-300',
        destructive: 'border-rose-400/30 bg-rose-400/[0.07] text-mist-300',
        success: 'border-teal-400/25 bg-teal-400/[0.07] text-mist-300',
        warning: 'border-amber-400/25 bg-amber-400/[0.07] text-mist-300',
      },
    },
    defaultVariants: {
      variant: 'default',
    },
  },
)

export interface AlertProps
  extends HTMLAttributes<HTMLDivElement>,
    VariantProps<typeof alertVariants> {}

export function Alert({ className, variant, ...props }: AlertProps) {
  return <div className={cn(alertVariants({ variant }), className)} {...props} />
}

export function AlertTitle({ className, ...props }: HTMLAttributes<HTMLParagraphElement>) {
  return (
    <p
      className={cn('text-sm leading-none font-semibold tracking-tight text-mist-100', className)}
      {...props}
    />
  )
}

export function AlertDescription({ className, ...props }: HTMLAttributes<HTMLDivElement>) {
  return <div className={cn('text-sm leading-relaxed text-mist-300', className)} {...props} />
}

export { alertVariants }
