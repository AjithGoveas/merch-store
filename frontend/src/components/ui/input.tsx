import { forwardRef, type InputHTMLAttributes } from 'react'
import { cn } from '../../lib/utils'

const Input = forwardRef<HTMLInputElement, InputHTMLAttributes<HTMLInputElement>>(
  ({ className, type, ...props }, ref) => (
    <input
      ref={ref}
      type={type}
      className={cn(
        'flex h-10 w-full rounded-xl border border-ink-600 bg-ink-900/90 px-3.5 py-2 text-sm text-mist-100 outline-none transition placeholder:text-mist-600 hover:border-ink-500 focus-visible:border-lime-400/70 focus-visible:ring-2 focus-visible:ring-lime-400/15 disabled:cursor-not-allowed disabled:opacity-50',
        className,
      )}
      {...props}
    />
  ),
)
Input.displayName = 'Input'

export { Input }
