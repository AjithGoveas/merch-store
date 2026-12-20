import { ChevronLeft, ChevronRight } from 'lucide-react'
import type { PageMeta } from '../types'
import { Button } from './ui'

export function Pagination({
  page,
  onChange,
  disabled = false,
}: {
  page: PageMeta
  onChange: (page: number) => void
  disabled?: boolean
}) {
  if (page.totalElements === 0) return null
  const from = page.number * page.size + 1
  const to = Math.min(page.totalElements, (page.number + 1) * page.size)
  const hasPrevious = page.number > 0
  const hasNext = page.number + 1 < page.totalPages

  return (
    <div className="flex flex-wrap items-center justify-between gap-3 border-t border-ink-700/70 px-4 py-3.5">
      <p className="font-mono text-[11px] tabular-nums text-mist-500">
        Showing <span className="text-mist-300">{from}</span>–
        <span className="text-mist-300">{to}</span> of{' '}
        <span className="text-mist-300">{page.totalElements}</span>
      </p>
      <div className="flex items-center gap-2">
        <Button
          variant="outline"
          size="icon"
          className="h-8 w-8 rounded-lg"
          onClick={() => onChange(page.number - 1)}
          disabled={disabled || !hasPrevious}
          aria-label="Previous page"
        >
          <ChevronLeft className="h-4 w-4" />
        </Button>
        <span className="min-w-20 text-center font-mono text-[11px] tabular-nums text-mist-500">
          Page <span className="text-mist-100">{page.number + 1}</span> /{' '}
          {Math.max(page.totalPages, 1)}
        </span>
        <Button
          variant="outline"
          size="icon"
          className="h-8 w-8 rounded-lg"
          onClick={() => onChange(page.number + 1)}
          disabled={disabled || !hasNext}
          aria-label="Next page"
        >
          <ChevronRight className="h-4 w-4" />
        </Button>
      </div>
    </div>
  )
}
