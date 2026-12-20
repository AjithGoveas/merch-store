import { useEffect, useState, type FormEvent } from 'react'
import {
  ArrowDownToLine,
  ArrowLeftRight,
  ArrowUpFromLine,
  History,
  RefreshCw,
  Scale,
  type LucideIcon,
} from 'lucide-react'
import { api, toApiError, type ApiError } from '../api'
import { formatDateTime } from '../format'
import type {
  InventoryItem,
  LedgerTarget,
  MovementType,
  PageResponse,
  Product,
  StockMovement,
  Warehouse,
} from '../types'
import { ProblemAlert, SuccessBanner, TableSkeleton } from '../components/feedback'
import { Pagination } from '../components/pagination'
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
  Input,
  Label,
  Select,
  StatusDot,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '../components/ui'

const HISTORY_PAGE_SIZE = 8

const movementOptions: {
  value: MovementType
  hint: string
  active: string
  icon: LucideIcon
}[] = [
  {
    value: 'INBOUND',
    hint: 'Receiving',
    active: 'border-teal-400/50 bg-teal-400/10 text-teal-400',
    icon: ArrowDownToLine,
  },
  {
    value: 'OUTBOUND',
    hint: 'Shipping',
    active: 'border-rose-400/50 bg-rose-400/10 text-rose-400',
    icon: ArrowUpFromLine,
  },
  {
    value: 'ADJUSTMENT',
    hint: 'Correction',
    active: 'border-violet-400/50 bg-violet-400/10 text-violet-400',
    icon: Scale,
  },
]

const movementBadgeVariant: Record<MovementType, 'inbound' | 'outbound' | 'adjustment'> = {
  INBOUND: 'inbound',
  OUTBOUND: 'outbound',
  ADJUSTMENT: 'adjustment',
}

export function Movements({ target }: { target: LedgerTarget | null }) {
  const [products, setProducts] = useState<Product[]>([])
  const [warehouses, setWarehouses] = useState<Warehouse[]>([])
  const [optionsLoading, setOptionsLoading] = useState(true)
  const [optionsError, setOptionsError] = useState<ApiError | null>(null)

  const [productId, setProductId] = useState(
    target?.intent === 'restock' ? String(target.productId) : '',
  )
  const [warehouseId, setWarehouseId] = useState(
    target?.intent === 'restock' ? String(target.warehouseId) : '',
  )
  const [movementType, setMovementType] = useState<MovementType>('INBOUND')
  const [quantity, setQuantity] = useState('')
  const [reorderThreshold, setReorderThreshold] = useState('')
  const [referenceId, setReferenceId] = useState('')
  const [reason, setReason] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [formError, setFormError] = useState<ApiError | null>(null)
  const [success, setSuccess] = useState<string | null>(null)

  const [ledgerWarehouseId, setLedgerWarehouseId] = useState(
    target ? String(target.warehouseId) : '',
  )
  const [slots, setSlots] = useState<InventoryItem[]>([])
  const [slotsLoading, setSlotsLoading] = useState(false)
  const [slotsError, setSlotsError] = useState<ApiError | null>(null)
  const [ledgerItemId, setLedgerItemId] = useState<number | undefined>(target?.inventoryItemId)
  const [ledgerLabel, setLedgerLabel] = useState(target?.label ?? '')
  const [historyPage, setHistoryPage] = useState(0)
  const [history, setHistory] = useState<PageResponse<StockMovement> | null>(null)
  const [historyLoading, setHistoryLoading] = useState(false)
  const [historyError, setHistoryError] = useState<ApiError | null>(null)
  const [slotsReloadKey, setSlotsReloadKey] = useState(0)
  const [historyReloadKey, setHistoryReloadKey] = useState(0)

  useEffect(() => {
    let cancelled = false
    Promise.all([
      api.listProducts({ page: 0, size: 200, sort: 'id' }),
      api.listWarehouses({ page: 0, size: 200, sort: 'id', activeOnly: false }),
    ])
      .then(([productPage, warehousePage]) => {
        if (cancelled) return
        setProducts(productPage.content)
        setWarehouses(warehousePage.content)
      })
      .catch((err: unknown) => {
        if (!cancelled) setOptionsError(toApiError(err))
      })
      .finally(() => {
        if (!cancelled) setOptionsLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    if (!ledgerWarehouseId) {
      setSlots([])
      setSlotsLoading(false)
      return
    }
    let cancelled = false
    setSlotsLoading(true)
    setSlotsError(null)
    api
      .getInventoryByWarehouse(Number(ledgerWarehouseId))
      .then((response) => {
        if (!cancelled) setSlots(response)
      })
      .catch((err: unknown) => {
        if (!cancelled) setSlotsError(toApiError(err))
      })
      .finally(() => {
        if (!cancelled) setSlotsLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [ledgerWarehouseId, slotsReloadKey])

  useEffect(() => {
    if (!ledgerItemId) {
      setHistory(null)
      setHistoryLoading(false)
      return
    }
    let cancelled = false
    setHistoryLoading(true)
    setHistoryError(null)
    api
      .getMovementHistory(ledgerItemId, {
        page: historyPage,
        size: HISTORY_PAGE_SIZE,
        sort: 'createdAt,desc',
      })
      .then((response) => {
        if (!cancelled) setHistory(response)
      })
      .catch((err: unknown) => {
        if (!cancelled) setHistoryError(toApiError(err))
      })
      .finally(() => {
        if (!cancelled) setHistoryLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [ledgerItemId, historyPage, historyReloadKey])

  async function handleRecord(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSubmitting(true)
    setFormError(null)
    setSuccess(null)

    const product = products.find((item) => item.id === Number(productId))
    const warehouse = warehouses.find((item) => item.id === Number(warehouseId))

    try {
      const recorded = await api.recordMovement({
        productId: Number(productId),
        warehouseId: Number(warehouseId),
        movementType,
        quantity: Number(quantity),
        reorderThreshold:
          reorderThreshold.trim() === '' ? undefined : Number(reorderThreshold),
        referenceId: referenceId.trim() || undefined,
        reason: reason.trim() || undefined,
      })

      const signedDelta =
        recorded.quantityDelta > 0 ? `+${recorded.quantityDelta}` : String(recorded.quantityDelta)
      setSuccess(
        `Movement #${recorded.id} recorded — ${recorded.movementType} ${signedDelta}, balance now ${recorded.balanceAfter}.`,
      )
      setQuantity('')
      setReferenceId('')
      setReason('')

      const label = `${product?.sku ?? 'Item'} @ ${warehouse?.code ?? 'Warehouse'}`
      setLedgerWarehouseId(String(warehouseId))
      setLedgerItemId(recorded.inventoryItemId)
      setLedgerLabel(label)
      setHistory(null)
      setHistoryPage(0)
      setSlotsReloadKey((key) => key + 1)
      setHistoryReloadKey((key) => key + 1)
    } catch (err) {
      setFormError(toApiError(err))
    } finally {
      setSubmitting(false)
    }
  }

  function selectLedgerItem(value: string) {
    if (!value) {
      setLedgerItemId(undefined)
      setLedgerLabel('')
      setHistory(null)
      return
    }
    const selected = slots.find((slot) => slot.id === Number(value))
    setLedgerItemId(Number(value))
    setLedgerLabel(selected ? `${selected.productSku} @ ${selected.warehouseCode}` : '')
    setHistory(null)
    setHistoryPage(0)
  }

  const selectedSlot = slots.find((slot) => slot.id === ledgerItemId)
  const displayLabel = selectedSlot
    ? `${selectedSlot.productSku} @ ${selectedSlot.warehouseCode}`
    : ledgerLabel
  const historyItems = history?.content ?? []
  const isAdjustment = movementType === 'ADJUSTMENT'

  return (
    <div className="space-y-6">
      <header>
        <p className="font-mono text-[10px] font-semibold tracking-[0.22em] text-lime-400/90 uppercase">
          Ledger / 04
        </p>
        <h1 className="mt-2 text-3xl font-semibold tracking-tight text-mist-100 sm:text-4xl">
          Stock movements
        </h1>
        <p className="mt-2 max-w-3xl text-sm leading-relaxed text-mist-500">
          Every stock change is recorded atomically as an append-only ledger entry. Record inbound,
          outbound, or signed adjustments, then inspect any slot’s full history below.
        </p>
      </header>

      <ProblemAlert error={optionsError} onDismiss={() => setOptionsError(null)} />

      <div className="grid gap-6 xl:grid-cols-12">
        <Card className="h-fit xl:col-span-5">
          <CardHeader>
            <div className="flex items-start gap-3">
              <span className="rounded-xl border border-lime-400/25 bg-lime-400/10 p-2.5 text-lime-400">
                <ArrowLeftRight className="h-4 w-4" />
              </span>
              <div>
                <CardTitle>Record a movement</CardTitle>
                <CardDescription className="mt-1">
                  Product + warehouse resolves to a single stock slot. Inbound adds stock, outbound
                  removes it, and adjustments apply a signed delta.
                </CardDescription>
              </div>
            </div>
          </CardHeader>

          <CardContent>
            <form onSubmit={handleRecord} className="space-y-4">
              <ProblemAlert error={formError} onDismiss={() => setFormError(null)} />
              {success && <SuccessBanner onDismiss={() => setSuccess(null)}>{success}</SuccessBanner>}

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <Label htmlFor="movement-product">Product</Label>
                  <Select
                    id="movement-product"
                    className="text-xs"
                    required
                    disabled={optionsLoading}
                    value={productId}
                    onChange={(event) => setProductId(event.target.value)}
                  >
                    <option value="">Select product</option>
                    {products.map((product) => (
                      <option key={product.id} value={product.id}>
                        {product.sku} · {product.name}
                      </option>
                    ))}
                  </Select>
                </div>
                <div>
                  <Label htmlFor="movement-warehouse">Warehouse</Label>
                  <Select
                    id="movement-warehouse"
                    className="text-xs"
                    required
                    disabled={optionsLoading}
                    value={warehouseId}
                    onChange={(event) => setWarehouseId(event.target.value)}
                  >
                    <option value="">Select warehouse</option>
                    {warehouses.map((warehouse) => (
                      <option
                        key={warehouse.id}
                        value={warehouse.id}
                        disabled={!warehouse.active}
                      >
                        {warehouse.code} · {warehouse.name}
                        {warehouse.active ? '' : ' (inactive)'}
                      </option>
                    ))}
                  </Select>
                </div>
              </div>

              <div>
                <span className="mb-1.5 block text-[10px] font-semibold tracking-[0.16em] text-mist-500 uppercase">
                  Movement type
                </span>
                <div className="grid grid-cols-3 gap-2">
                  {movementOptions.map((option) => {
                    const Icon = option.icon
                    const selected = movementType === option.value
                    return (
                      <button
                        key={option.value}
                        type="button"
                        aria-pressed={selected}
                        onClick={() => setMovementType(option.value)}
                        className={`rounded-xl border px-3 py-2.5 text-left transition ${
                          selected
                            ? option.active
                            : 'border-ink-600 bg-ink-900/60 text-mist-300 hover:border-ink-500'
                        }`}
                      >
                        <span className="flex items-center gap-1.5 font-mono text-[10px] font-semibold tracking-[0.08em]">
                          <Icon className="h-3.5 w-3.5" />
                          {option.value}
                        </span>
                        <span className="mt-1 block text-[10px] text-current opacity-70">
                          {option.hint}
                        </span>
                      </button>
                    )
                  })}
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <Label htmlFor="movement-quantity">
                    {isAdjustment ? 'Quantity delta' : 'Quantity'}
                  </Label>
                  <Input
                    id="movement-quantity"
                    className="font-mono"
                    type="number"
                    step="1"
                    min={isAdjustment ? undefined : 1}
                    required
                    placeholder={isAdjustment ? '-5 or 5' : '10'}
                    value={quantity}
                    onChange={(event) => setQuantity(event.target.value)}
                  />
                </div>
                <div>
                  <Label htmlFor="movement-threshold">
                    Reorder threshold{' '}
                    <span className="tracking-normal text-mist-600 normal-case">optional</span>
                  </Label>
                  <Input
                    id="movement-threshold"
                    className="font-mono"
                    type="number"
                    min="0"
                    step="1"
                    placeholder="Keep current"
                    value={reorderThreshold}
                    onChange={(event) => setReorderThreshold(event.target.value)}
                  />
                </div>
              </div>
              <p className="-mt-2 text-[11px] leading-relaxed text-mist-500">
                {isAdjustment
                  ? 'Signed delta: positive adds stock, negative removes it. Must not be zero.'
                  : movementType === 'INBOUND'
                    ? 'Positive quantity added to available stock.'
                    : 'Positive quantity subtracted from available stock.'}
              </p>

              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <Label htmlFor="movement-reference">
                    Reference ID{' '}
                    <span className="tracking-normal text-mist-600 normal-case">optional</span>
                  </Label>
                  <Input
                    id="movement-reference"
                    className="font-mono text-xs"
                    maxLength={100}
                    placeholder="PO-1042"
                    value={referenceId}
                    onChange={(event) => setReferenceId(event.target.value)}
                  />
                </div>
                <div>
                  <Label htmlFor="movement-reason">
                    Reason{' '}
                    <span className="tracking-normal text-mist-600 normal-case">optional</span>
                  </Label>
                  <Input
                    id="movement-reason"
                    className="text-xs"
                    maxLength={255}
                    placeholder="Cycle count correction"
                    value={reason}
                    onChange={(event) => setReason(event.target.value)}
                  />
                </div>
              </div>

              <Button type="submit" className="w-full" disabled={submitting || optionsLoading}>
                {submitting ? 'Recording movement…' : 'Record movement'}
              </Button>
            </form>
          </CardContent>
        </Card>

        <Card className="overflow-hidden xl:col-span-7">
          <CardHeader className="border-b border-ink-700/70">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div className="flex items-start gap-3">
                <span className="rounded-xl border border-ink-600 bg-ink-900/70 p-2.5 text-mist-300">
                  <History className="h-4 w-4" />
                </span>
                <div>
                  <CardTitle>Audit ledger</CardTitle>
                  <CardDescription className="mt-1">
                    Movement history for one inventory slot, newest first.
                  </CardDescription>
                </div>
              </div>
              {ledgerItemId && (
                <Button
                  variant="outline"
                  size="icon"
                  aria-label="Refresh history"
                  onClick={() => setHistoryReloadKey((key) => key + 1)}
                  disabled={historyLoading}
                >
                  <RefreshCw className={`h-3.5 w-3.5 ${historyLoading ? 'animate-spin' : ''}`} />
                </Button>
              )}
            </div>

            <div className="mt-4 grid gap-3 sm:grid-cols-2">
              <div>
                <Label htmlFor="ledger-warehouse">Warehouse</Label>
                <Select
                  id="ledger-warehouse"
                  className="text-xs"
                  value={ledgerWarehouseId}
                  onChange={(event) => {
                    setLedgerWarehouseId(event.target.value)
                    setSlots([])
                    setLedgerItemId(undefined)
                    setLedgerLabel('')
                    setHistory(null)
                    setHistoryPage(0)
                  }}
                >
                  <option value="">Select warehouse</option>
                  {warehouses.map((warehouse) => (
                    <option key={warehouse.id} value={warehouse.id}>
                      {warehouse.code} · {warehouse.name}
                      {warehouse.active ? '' : ' (inactive)'}
                    </option>
                  ))}
                </Select>
              </div>
              <div>
                <Label htmlFor="ledger-item">Inventory item</Label>
                <Select
                  id="ledger-item"
                  className="text-xs"
                  value={ledgerItemId ? String(ledgerItemId) : ''}
                  disabled={!ledgerWarehouseId || slotsLoading}
                  onChange={(event) => selectLedgerItem(event.target.value)}
                >
                  <option value="">
                    {slotsLoading ? 'Loading slots…' : 'Select inventory item'}
                  </option>
                  {slots.map((slot) => (
                    <option key={slot.id} value={slot.id}>
                      {slot.productSku} · {slot.productName} ({slot.availableQuantity})
                    </option>
                  ))}
                </Select>
              </div>
            </div>

            {slotsError && (
              <div className="mt-4">
                <ProblemAlert error={slotsError} onDismiss={() => setSlotsError(null)} />
              </div>
            )}

            {ledgerItemId && (
              <div className="mt-4 flex flex-wrap items-center gap-2.5 rounded-xl border border-ink-700 bg-ink-900/60 px-3.5 py-3">
                <span className="font-mono text-xs font-semibold text-lime-400">
                  {displayLabel}
                </span>
                {selectedSlot && (
                  <>
                    <span className="text-xs text-mist-500">
                      Available{' '}
                      <span className="font-mono tabular-nums text-mist-100">
                        {selectedSlot.availableQuantity}
                      </span>
                    </span>
                    <span className="text-xs text-mist-500">
                      Threshold{' '}
                      <span className="font-mono tabular-nums text-mist-300">
                        {selectedSlot.reorderThreshold}
                      </span>
                    </span>
                    <Badge variant={selectedSlot.lowStock ? 'low-stock' : 'healthy'}>
                      <StatusDot />
                      {selectedSlot.lowStock ? 'Low stock' : 'Healthy'}
                    </Badge>
                  </>
                )}
              </div>
            )}
          </CardHeader>

          {!ledgerWarehouseId ? (
            <div className="px-6 py-14 text-center">
              <div className="mx-auto flex max-w-sm flex-col items-center gap-2">
                <span className="rounded-xl border border-ink-600 bg-ink-900/70 p-2.5 text-mist-300">
                  <History className="h-5 w-5" />
                </span>
                <p className="text-sm font-medium text-mist-300">Choose a warehouse</p>
                <p className="text-xs leading-relaxed text-mist-500">
                  Pick a warehouse to load its inventory slots, then open one slot’s ledger.
                </p>
              </div>
            </div>
          ) : !ledgerItemId ? (
            <div className="px-6 py-14 text-center">
              <div className="mx-auto flex max-w-sm flex-col items-center gap-2">
                <span className="rounded-xl border border-ink-600 bg-ink-900/70 p-2.5 text-mist-300">
                  <History className="h-5 w-5" />
                </span>
                <p className="text-sm font-medium text-mist-300">
                  {slotsLoading ? 'Loading inventory slots…' : 'Choose an inventory item'}
                </p>
                <p className="text-xs leading-relaxed text-mist-500">
                  {!slotsLoading && slots.length === 0
                    ? 'No inventory exists in this warehouse yet. Record a movement to create a slot.'
                    : 'Select a product slot above to inspect its audit trail.'}
                </p>
              </div>
            </div>
          ) : (
            <>
              {historyError && (
                <div className="p-4">
                  <ProblemAlert error={historyError} onDismiss={() => setHistoryError(null)} />
                </div>
              )}
              <Table className="min-w-[700px]">
                <TableHeader>
                  <TableRow className="border-t-0 hover:bg-transparent">
                    <TableHead>When</TableHead>
                    <TableHead>Type</TableHead>
                    <TableHead className="text-right">Delta</TableHead>
                    <TableHead className="text-right">Balance</TableHead>
                    <TableHead>Reference</TableHead>
                    <TableHead>Reason</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {historyLoading && historyItems.length === 0 ? (
                    <TableSkeleton columns={6} rows={5} />
                  ) : historyItems.length === 0 ? (
                    <TableRow className="hover:bg-transparent">
                      <TableCell colSpan={6} className="px-4 py-14 text-center">
                        <div className="mx-auto flex max-w-sm flex-col items-center gap-2">
                          <span className="rounded-xl border border-ink-600 bg-ink-900/70 p-2.5 text-mist-300">
                            <History className="h-5 w-5" />
                          </span>
                          <p className="text-sm font-medium text-mist-300">No movements recorded</p>
                          <p className="text-xs leading-relaxed text-mist-500">
                            This inventory slot has no ledger entries yet. Record a movement to
                            create its first entry.
                          </p>
                        </div>
                      </TableCell>
                    </TableRow>
                  ) : (
                    historyItems.map((movement) => (
                      <TableRow key={movement.id}>
                        <TableCell className="font-mono text-xs text-mist-500">
                          {formatDateTime(movement.createdAt)}
                        </TableCell>
                        <TableCell>
                          <Badge variant={movementBadgeVariant[movement.movementType]}>
                            <StatusDot />
                            {movement.movementType}
                          </Badge>
                        </TableCell>
                        <TableCell
                          className={`text-right font-mono font-semibold tabular-nums ${
                            movement.quantityDelta > 0 ? 'text-teal-400' : 'text-rose-400'
                          }`}
                        >
                          {movement.quantityDelta > 0
                            ? `+${movement.quantityDelta}`
                            : movement.quantityDelta}
                        </TableCell>
                        <TableCell className="text-right font-mono tabular-nums text-mist-100">
                          {movement.balanceAfter}
                        </TableCell>
                        <TableCell className="font-mono text-xs">
                          {movement.referenceId ?? '—'}
                        </TableCell>
                        <TableCell
                          className="max-w-56 truncate text-xs"
                          title={movement.reason ?? ''}
                        >
                          {movement.reason ?? '—'}
                        </TableCell>
                      </TableRow>
                    ))
                  )}
                </TableBody>
              </Table>
              {history && (
                <Pagination
                  page={history.page}
                  onChange={setHistoryPage}
                  disabled={historyLoading}
                />
              )}
            </>
          )}
        </Card>
      </div>
    </div>
  )
}
