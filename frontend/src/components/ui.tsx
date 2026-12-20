import { useEffect, type ReactNode } from 'react'
import type { ApiError } from '../api'
import type { MovementType, PageMeta } from '../types'
import {
  AlertTriangleIcon,
  CheckIcon,
  ChevronLeftIcon,
  ChevronRightIcon,
  XIcon,
} from './icons'

export function Alert({ error, onDismiss }: { error: ApiError | null; onDismiss?: () => void }) {
  if (!error) return null
  const fields = Object.entries(error.fieldErrors)

  return (
    <div
      role="alert"
      className="flex items-start gap-3 rounded-xl border border-rose-400/30 bg-rose-400/[0.07] p-4 text-sm"
    >
      <span className="mt-0.5 shrink-0 text-rose-400">
        <AlertTriangleIcon width={17} height={17} />
      </span>
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2">
          <p className="font-semibold text-rose-400">{error.title}</p>
          {error.status > 0 && (
            <span className="num rounded-md border border-rose-400/25 px-1.5 py-0.5 text-[10px] text-rose-400/90">
              HTTP {error.status}
            </span>
          )}
        </div>
        <p className="mt-1 text-mist-300">{error.detail}</p>
        {fields.length > 0 && (
          <ul className="mt-2.5 grid gap-1.5 border-t border-rose-400/15 pt-2.5">
            {fields.map(([field, message]) => (
              <li key={field} className="flex flex-wrap gap-x-2 text-xs">
                <span className="font-mono font-semibold text-rose-400">{field}</span>
                <span className="text-mist-300">{message}</span>
              </li>
            ))}
          </ul>
        )}
      </div>
      {onDismiss && (
        <button
          type="button"
          onClick={onDismiss}
          aria-label="Dismiss error"
          className="shrink-0 rounded-lg p-1 text-mist-500 transition hover:bg-rose-400/10 hover:text-mist-100"
        >
          <XIcon width={15} height={15} />
        </button>
      )}
    </div>
  )
}

export function Notice({ children, onDismiss }: { children: ReactNode; onDismiss?: () => void }) {
  return (
    <div
      role="status"
      className="flex items-start gap-3 rounded-xl border border-teal-400/25 bg-teal-400/[0.07] p-4 text-sm"
    >
      <span className="mt-0.5 shrink-0 text-teal-400">
        <CheckIcon width={17} height={17} />
      </span>
      <div className="min-w-0 flex-1 text-mist-300">{children}</div>
      {onDismiss && (
        <button
          type="button"
          onClick={onDismiss}
          aria-label="Dismiss message"
          className="shrink-0 rounded-lg p-1 text-mist-500 transition hover:bg-teal-400/10 hover:text-mist-100"
        >
          <XIcon width={15} height={15} />
        </button>
      )}
    </div>
  )
}

export function Modal({
  title,
  description,
  onClose,
  children,
}: {
  title: string
  description?: string
  onClose: () => void
  children: ReactNode
}) {
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose()
    }
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    window.addEventListener('keydown', onKeyDown)
    return () => {
      document.body.style.overflow = previousOverflow
      window.removeEventListener('keydown', onKeyDown)
    }
  }, [onClose])

  return (
    <div
      className="animate-overlay-in fixed inset-0 z-50 flex items-end justify-center overflow-y-auto bg-ink-950/80 p-4 backdrop-blur-sm sm:items-center"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose()
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label={title}
        className="animate-panel-in panel my-auto w-full max-w-lg p-5 sm:p-6"
      >
        <div className="mb-5 flex items-start justify-between gap-4">
          <div>
            <h2 className="text-xl font-semibold tracking-tight text-mist-100">{title}</h2>
            {description && <p className="mt-1 text-sm text-mist-500">{description}</p>}
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close dialog"
            className="rounded-lg border border-ink-600 p-1.5 text-mist-500 transition hover:border-ink-500 hover:text-mist-100"
          >
            <XIcon width={16} height={16} />
          </button>
        </div>
        {children}
      </div>
    </div>
  )
}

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
      <p className="num text-[11px] text-mist-500">
        Showing <span className="text-mist-300">{from}</span>–
        <span className="text-mist-300">{to}</span> of{' '}
        <span className="text-mist-300">{page.totalElements}</span>
      </p>
      <div className="flex items-center gap-2">
        <button
          type="button"
          className="btn-ghost px-2.5 py-1.5"
          onClick={() => onChange(page.number - 1)}
          disabled={disabled || !hasPrevious}
          aria-label="Previous page"
        >
          <ChevronLeftIcon width={15} height={15} />
        </button>
        <span className="num min-w-20 text-center text-[11px] text-mist-500">
          Page <span className="text-mist-100">{page.number + 1}</span> / {Math.max(page.totalPages, 1)}
        </span>
        <button
          type="button"
          className="btn-ghost px-2.5 py-1.5"
          onClick={() => onChange(page.number + 1)}
          disabled={disabled || !hasNext}
          aria-label="Next page"
        >
          <ChevronRightIcon width={15} height={15} />
        </button>
      </div>
    </div>
  )
}

const movementStyles: Record<MovementType, string> = {
  INBOUND: 'border-teal-400/25 bg-teal-400/10 text-teal-400',
  OUTBOUND: 'border-rose-400/25 bg-rose-400/10 text-rose-400',
  ADJUSTMENT: 'border-violet-400/25 bg-violet-400/10 text-violet-400',
}

export function MovementBadge({ type }: { type: MovementType }) {
  return (
    <span className={`badge border ${movementStyles[type]}`}>
      <span className="h-1.5 w-1.5 rounded-full bg-current" />
      {type}
    </span>
  )
}

export function StockBadge({ lowStock }: { lowStock: boolean }) {
  if (lowStock) {
    return (
      <span className="badge border border-amber-400/25 bg-amber-400/10 text-amber-400">
        <span className="h-1.5 w-1.5 rounded-full bg-current" />
        Low stock
      </span>
    )
  }
  return (
    <span className="badge border border-teal-400/25 bg-teal-400/10 text-teal-400">
      <span className="h-1.5 w-1.5 rounded-full bg-current" />
      Healthy
    </span>
  )
}

export function ActiveBadge({ active }: { active: boolean }) {
  return active ? (
    <span className="badge border border-teal-400/25 bg-teal-400/10 text-teal-400">
      <span className="h-1.5 w-1.5 rounded-full bg-current" />
      Active
    </span>
  ) : (
    <span className="badge border border-ink-500 bg-ink-700/60 text-mist-500">
      <span className="h-1.5 w-1.5 rounded-full bg-current" />
      Inactive
    </span>
  )
}

export function LoadingRow({ colSpan, label }: { colSpan: number; label: string }) {
  return (
    <tr>
      <td colSpan={colSpan} className="px-4 py-12 text-center text-sm text-mist-500">
        <span className="inline-flex items-center gap-2">
          <span className="h-3.5 w-3.5 animate-spin rounded-full border-2 border-ink-500 border-t-lime-400" />
          {label}
        </span>
      </td>
    </tr>
  )
}
