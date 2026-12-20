import { forwardRef, type TextareaHTMLAttributes } from 'react'
import { cn } from '../../lib/utils'

const Textarea = forwardRef<HTMLTextAreaElement, TextareaHTMLAttributes<HTMLTextAreaElement>>(
  ({ className, ...props }, ref) => (
    <textarea
      ref={ref}
      className={cn(
        'flex min-h-20 w-full resize-y rounded-xl border border-ink-600 bg-ink-900/90 px-3.5 py-2.5 text-sm text-mist-100 outline-none transition placeholder:text-mist-600 hover:border-ink-500 focus-visible:border-lime-400/70 focus-visible:ring-2 focus-visible:ring-lime-400/15 disabled:cursor-not-allowed disabled:opacity-50',
        className,
      )}
      {...props}
    />
  ),
)
Textarea.displayName = 'Textarea'

export { Textarea }
