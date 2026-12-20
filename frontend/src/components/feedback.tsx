import type { ReactNode } from 'react'
import { AlertTriangle, CheckCircle2, X } from 'lucide-react'
import type { ApiError } from '../api'
import { cn } from '../lib/utils'
import {
  Alert,
  AlertDescription,
  AlertTitle,
  Badge,
  Button,
  Skeleton,
  TableCell,
  TableRow,
} from './ui'

export function ProblemAlert({
  error,
  onDismiss,
}: {
  error: ApiError | null
  onDismiss?: () => void
}) {
  if (!error) return null
  const fields = Object.entries(error.fieldErrors)

  return (
    <Alert variant="destructive" role="alert">
      <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2">
          <AlertTitle className="text-rose-400">{error.title}</AlertTitle>
          {error.status > 0 && (
            <Badge variant="outline" className="border-rose-400/25 text-rose-400">
              HTTP {error.status}
            </Badge>
          )}
        </div>
        <AlertDescription className="mt-1.5">{error.detail}</AlertDescription>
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
        <Button
          variant="ghost"
          size="icon"
          onClick={onDismiss}
          aria-label="Dismiss error"
          className="-mt-1 -mr-1 h-7 w-7 shrink-0 text-mist-500 hover:bg-rose-400/10 hover:text-mist-100"
        >
          <X className="h-4 w-4" />
        </Button>
      )}
    </Alert>
  )
}

export function SuccessBanner({
  children,
  onDismiss,
}: {
  children: ReactNode
  onDismiss?: () => void
}) {
  return (
    <Alert variant="success" role="status">
      <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-teal-400" />
      <AlertDescription className="min-w-0 flex-1">{children}</AlertDescription>
      {onDismiss && (
        <Button
          variant="ghost"
          size="icon"
          onClick={onDismiss}
          aria-label="Dismiss message"
          className="-mt-1 -mr-1 h-7 w-7 shrink-0 text-mist-500 hover:bg-teal-400/10 hover:text-mist-100"
        >
          <X className="h-4 w-4" />
        </Button>
      )}
    </Alert>
  )
}

export function TableSkeleton({
  columns,
  rows = 4,
  cellClassName,
}: {
  columns: number
  rows?: number
  cellClassName?: string
}) {
  return (
    <>
      {Array.from({ length: rows }).map((_, row) => (
        <TableRow key={row} className="hover:bg-transparent">
          {Array.from({ length: columns }).map((_, column) => (
            <TableCell key={column} className={cellClassName}>
              <Skeleton
                className={cn(
                  'h-4',
                  column === 0 ? 'w-10' : column === columns - 1 ? 'w-16' : 'w-full max-w-32',
                )}
              />
            </TableCell>
          ))}
        </TableRow>
      ))}
    </>
  )
}
