import { forwardRef, type SelectHTMLAttributes } from 'react'
import { ChevronDown } from 'lucide-react'
import { cn } from '../../lib/utils'

const Select = forwardRef<HTMLSelectElement, SelectHTMLAttributes<HTMLSelectElement>>(
  ({ className, children, ...props }, ref) => (
    <div className="relative">
      <select
        ref={ref}
        className={cn(
          'flex h-10 w-full appearance-none rounded-xl border border-ink-600 bg-ink-900/90 py-2 pr-9 pl-3.5 text-sm text-mist-100 outline-none transition hover:border-ink-500 focus-visible:border-lime-400/70 focus-visible:ring-2 focus-visible:ring-lime-400/15 disabled:cursor-not-allowed disabled:opacity-50',
          className,
        )}
        {...props}
      >
        {children}
      </select>
      <ChevronDown
        aria-hidden="true"
        className="pointer-events-none absolute top-1/2 right-3 h-4 w-4 -translate-y-1/2 text-mist-500"
      />
    </div>
  ),
)
Select.displayName = 'Select'

export { Select }
