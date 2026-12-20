import { useEffect, useState, type FormEvent } from 'react'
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
import { RefreshIcon, SwapIcon } from '../components/icons'
import {
  Alert,
  LoadingRow,
  MovementBadge,
  Notice,
  Pagination,
  StockBadge,
} from '../components/ui'

const HISTORY_PAGE_SIZE = 8

const movementOptions: {
  value: MovementType
  hint: string
  active: string
  dot: string
}[] = [
  {
    value: 'INBOUND',
    hint: 'Receiving',
    active: 'border-teal-400/50 bg-teal-400/10 text-teal-400',
    dot: 'bg-teal-400',
  },
  {
    value: 'OUTBOUND',
    hint: 'Shipping',
    active: 'border-rose-400/50 bg-rose-400/10 text-rose-400',
    dot: 'bg-rose-400',
  },
  {
    value: 'ADJUSTMENT',
    hint: 'Correction',
    active: 'border-violet-400/50 bg-violet-400/10 text-violet-400',
    dot: 'bg-violet-400',
  },
]

export function Movements({ target }: { target: LedgerTarget | null }) {
  const [products, setProducts] = useState<Product[]>([])
  const [warehouses, setWarehouses] = useState<Warehouse[]>([])
  const [optionsLoading, setOptionsLoading] = useState(true)
  const [optionsError, setOptionsError] = useState<ApiError | null>(null)

  const [productId, setProductId] = useState('')
  const [warehouseId, setWarehouseId] = useState('')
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
  const [ledgerItemId, setLedgerItemId] = useState<number | undefined>(
    target?.inventoryItemId,
  )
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
        recorded.quantityDelta > 0
          ? `+${recorded.quantityDelta}`
          : String(recorded.quantityDelta)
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
    setLedgerLabel(
      selected ? `${selected.productSku} @ ${selected.warehouseCode}` : '',
    )
    setHistory(null)
    setHistoryPage(0)
  }

  const selectedSlot = slots.find((slot) => slot.id === ledgerItemId)
  const displayLabel = selectedSlot
    ? `${selectedSlot.productSku} @ ${selectedSlot.warehouseCode}`
    : ledgerLabel
  const historyItems = history?.content ?? []

  return (
    <div className="space-y-6">
      <header>
        <p className="eyebrow">Ledger / 04</p>
        <h1 className="mt-2 text-3xl font-semibold tracking-tight text-mist-100 sm:text-4xl">
          Stock movements
        </h1>
        <p className="mt-2 max-w-2xl text-sm leading-relaxed text-mist-500">
          Record stock in, stock out, or signed corrections. Every successful movement writes an
          immutable ledger entry and updates the balance in one transaction.
        </p>
      </header>

      {optionsError && <Alert error={optionsError} onDismiss={() => setOptionsError(null)} />}

      <div className="grid gap-6 xl:grid-cols-12">
        <section className="panel h-fit p-5 sm:p-6 xl:col-span-5">
          <div className="mb-5 flex items-start gap-3">
            <span className="rounded-xl border border-lime-400/25 bg-lime-400/10 p-2.5 text-lime-400">
              <SwapIcon width={18} height={18} />
            </span>
            <div>
              <h2 className="text-base font-semibold text-mist-100">Record a movement</h2>
              <p className="mt-0.5 text-xs text-mist-500">
                Product + warehouse resolves to a single stock slot.
              </p>
            </div>
          </div>

          <form onSubmit={handleRecord} className="space-y-4">
            {formError && <Alert error={formError} onDismiss={() => setFormError(null)} />}
            {success && <Notice onDismiss={() => setSuccess(null)}>{success}</Notice>}

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="movement-product" className="label">
                  Product
                </label>
                <select
                  id="movement-product"
                  className="input text-xs"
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
                </select>
              </div>
              <div>
                <label htmlFor="movement-warehouse" className="label">
                  Warehouse
                </label>
                <select
                  id="movement-warehouse"
                  className="input text-xs"
                  required
                  disabled={optionsLoading}
                  value={warehouseId}
                  onChange={(event) => setWarehouseId(event.target.value)}
                >
                  <option value="">Select warehouse</option>
                  {warehouses.map((warehouse) => (
                    <option key={warehouse.id} value={warehouse.id} disabled={!warehouse.active}>
                      {warehouse.code} · {warehouse.name}
                      {warehouse.active ? '' : ' (inactive)'}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div>
              <span className="label">Movement type</span>
              <div className="grid grid-cols-3 gap-2">
                {movementOptions.map((option) => {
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
                        <span className={`h-1.5 w-1.5 rounded-full ${option.dot}`} />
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
                <label htmlFor="movement-quantity" className="label">
                  {movementType === 'ADJUSTMENT' ? 'Quantity delta' : 'Quantity'}
                </label>
                <input
                  id="movement-quantity"
                  className="input num"
                  type="number"
                  step="1"
                  min={movementType === 'ADJUSTMENT' ? undefined : 1}
                  required
                  placeholder={movementType === 'ADJUSTMENT' ? '-5 or 5' : '10'}
                  value={quantity}
                  onChange={(event) => setQuantity(event.target.value)}
                />
              </div>
              <div>
                <label htmlFor="movement-threshold" className="label">
                  Reorder threshold <span className="normal-case tracking-normal text-mist-600">optional</span>
                </label>
                <input
                  id="movement-threshold"
                  className="input num"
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
              {movementType === 'ADJUSTMENT'
                ? 'Signed delta: positive adds stock, negative removes it. Must not be zero.'
                : movementType === 'INBOUND'
                  ? 'Positive quantity added to available stock.'
                  : 'Positive quantity subtracted from available stock.'}
            </p>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="movement-reference" className="label">
                  Reference ID <span className="normal-case tracking-normal text-mist-600">optional</span>
                </label>
                <input
                  id="movement-reference"
                  className="input font-mono text-xs"
                  maxLength={100}
                  placeholder="PO-1042"
                  value={referenceId}
                  onChange={(event) => setReferenceId(event.target.value)}
                />
              </div>
              <div>
                <label htmlFor="movement-reason" className="label">
                  Reason <span className="normal-case tracking-normal text-mist-600">optional</span>
                </label>
                <input
                  id="movement-reason"
                  className="input text-xs"
                  maxLength={255}
                  placeholder="Cycle count correction"
                  value={reason}
                  onChange={(event) => setReason(event.target.value)}
                />
              </div>
            </div>

            <button
              type="submit"
              className="btn-primary w-full"
              disabled={submitting || optionsLoading}
            >
              {submitting ? 'Recording movement…' : 'Record movement'}
            </button>
          </form>
        </section>

        <section className="panel overflow-hidden xl:col-span-7">
          <div className="border-b border-ink-700/70 p-5 sm:p-6">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <h2 className="text-base font-semibold text-mist-100">Audit trail</h2>
                <p className="mt-0.5 text-xs text-mist-500">
                  Movement history for one inventory slot, newest first.
                </p>
              </div>
              {ledgerItemId && (
                <button
                  type="button"
                  className="btn-ghost px-2.5 py-2"
                  aria-label="Refresh history"
                  onClick={() => setHistoryReloadKey((key) => key + 1)}
                  disabled={historyLoading}
                >
                  <RefreshIcon
                    width={15}
                    height={15}
                    className={historyLoading ? 'animate-spin' : ''}
                  />
                </button>
              )}
            </div>

            <div className="mt-4 grid gap-3 sm:grid-cols-2">
              <div>
                <label htmlFor="ledger-warehouse" className="label">
                  Warehouse
                </label>
                <select
                  id="ledger-warehouse"
                  className="input text-xs"
                  value={ledgerWarehouseId}
                  onChange={(event) => {
                    setLedgerWarehouseId(event.target.value)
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
                </select>
              </div>
              <div>
                <label htmlFor="ledger-item" className="label">
                  Inventory item
                </label>
                <select
                  id="ledger-item"
                  className="input text-xs"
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
                </select>
              </div>
            </div>

            {slotsError && (
              <div className="mt-4">
                <Alert error={slotsError} onDismiss={() => setSlotsError(null)} />
              </div>
            )}

            {ledgerItemId && (
              <div className="mt-4 flex flex-wrap items-center gap-2.5 rounded-xl border border-ink-700 bg-ink-900/60 px-3.5 py-3">
                <span className="num text-xs font-semibold text-lime-400">{displayLabel}</span>
                {selectedSlot && (
                  <>
                    <span className="text-xs text-mist-500">
                      Available <span className="num text-mist-100">{selectedSlot.availableQuantity}</span>
                    </span>
                    <span className="text-xs text-mist-500">
                      Threshold <span className="num text-mist-300">{selectedSlot.reorderThreshold}</span>
                    </span>
                    <StockBadge lowStock={selectedSlot.lowStock} />
                  </>
                )}
              </div>
            )}
          </div>

          {!ledgerWarehouseId ? (
            <div className="px-6 py-14 text-center">
              <p className="text-sm font-medium text-mist-300">Choose a warehouse</p>
              <p className="mt-1 text-xs text-mist-500">
                Pick a warehouse to load its inventory slots, then open one slot’s ledger.
              </p>
            </div>
          ) : !ledgerItemId ? (
            <div className="px-6 py-14 text-center">
              <p className="text-sm font-medium text-mist-300">
                {slotsLoading ? 'Loading inventory slots…' : 'Choose an inventory item'}
              </p>
              <p className="mt-1 text-xs text-mist-500">
                {!slotsLoading && slots.length === 0
                  ? 'No inventory exists in this warehouse yet. Record a movement to create a slot.'
                  : 'Select a product slot above to inspect its audit trail.'}
              </p>
            </div>
          ) : (
            <>
              {historyError && (
                <div className="p-4">
                  <Alert error={historyError} onDismiss={() => setHistoryError(null)} />
                </div>
              )}
              <div className="overflow-x-auto">
                <table className="w-full min-w-[700px] border-collapse">
                  <thead className="bg-ink-900/60">
                    <tr>
                      <th className="th">When</th>
                      <th className="th">Type</th>
                      <th className="th text-right">Delta</th>
                      <th className="th text-right">Balance</th>
                      <th className="th">Reference</th>
                      <th className="th">Reason</th>
                    </tr>
                  </thead>
                  <tbody>
                    {historyLoading && historyItems.length === 0 ? (
                      <LoadingRow colSpan={6} label="Loading movement history…" />
                    ) : historyItems.length === 0 ? (
                      <tr>
                        <td colSpan={6} className="px-4 py-12 text-center">
                          <p className="text-sm font-medium text-mist-300">No movements recorded</p>
                          <p className="mt-1 text-xs text-mist-500">
                            This inventory slot has no ledger entries yet.
                          </p>
                        </td>
                      </tr>
                    ) : (
                      historyItems.map((movement) => (
                        <tr key={movement.id} className="table-row">
                          <td className="td num text-xs text-mist-500">
                            {formatDateTime(movement.createdAt)}
                          </td>
                          <td className="td">
                            <MovementBadge type={movement.movementType} />
                          </td>
                          <td
                            className={`td num text-right font-semibold ${
                              movement.quantityDelta > 0 ? 'text-teal-400' : 'text-rose-400'
                            }`}
                          >
                            {movement.quantityDelta > 0
                              ? `+${movement.quantityDelta}`
                              : movement.quantityDelta}
                          </td>
                          <td className="td num text-right text-mist-100">
                            {movement.balanceAfter}
                          </td>
                          <td className="td num text-xs">{movement.referenceId ?? '—'}</td>
                          <td className="td max-w-56 truncate text-xs" title={movement.reason ?? ''}>
                            {movement.reason ?? '—'}
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
              {history && (
                <Pagination
                  page={history.page}
                  onChange={setHistoryPage}
                  disabled={historyLoading}
                />
              )}
            </>
          )}
        </section>
      </div>
    </div>
  )
}
