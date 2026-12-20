import type { LabelHTMLAttributes } from 'react'
import { cn } from '../../lib/utils'

export function Label({ className, ...props }: LabelHTMLAttributes<HTMLLabelElement>) {
  return (
    <label
      className={cn(
        'mb-1.5 block text-[10px] font-semibold tracking-[0.16em] text-mist-500 uppercase',
        className,
      )}
      {...props}
    />
  )
}
