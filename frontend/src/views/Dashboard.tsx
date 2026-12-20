import { useEffect, useState, type ReactNode } from 'react'
import { api, toApiError, type ApiError } from '../api'
import type { InventoryItem, LedgerTarget, PageResponse, Warehouse } from '../types'
import { AlertTriangleIcon, ArrowUpRightIcon, BoxIcon, RefreshIcon, WarehouseIcon } from '../components/icons'
import { Alert, LoadingRow, Pagination, StockBadge } from '../components/ui'

const PAGE_SIZE = 10

function StockMeter({ item }: { item: InventoryItem }) {
  const threshold = Math.max(item.reorderThreshold, 1)
  const percent = Math.min(100, Math.round((item.availableQuantity / threshold) * 100))
  return (
    <div className="flex items-center gap-2.5">
      <div className="h-1.5 w-24 overflow-hidden rounded-full bg-ink-700">
        <div
          className={`h-full rounded-full ${item.availableQuantity === 0 ? 'bg-rose-400' : 'bg-amber-400'}`}
          style={{ width: `${percent}%` }}
        />
      </div>
      <span className="num text-[10px] text-mist-500">{percent}%</span>
    </div>
  )
}

function SummaryCard({
  index,
  label,
  value,
  caption,
  accent,
  icon,
}: {
  index: string
  label: string
  value: number | null
  caption: string
  accent: string
  icon: ReactNode
}) {
  return (
    <div className="panel relative overflow-hidden p-5">
      <div className={`absolute inset-x-0 top-0 h-0.5 ${accent}`} />
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="font-mono text-[10px] font-semibold tracking-[0.18em] text-mist-500 uppercase">
            {index} / {label}
          </p>
          <p className="num mt-3 text-4xl font-semibold tracking-tight text-mist-100">
            {value === null ? '—' : value}
          </p>
          <p className="mt-1.5 text-xs text-mist-500">{caption}</p>
        </div>
        <span className="rounded-xl border border-ink-600 bg-ink-900/70 p-2.5 text-mist-300">{icon}</span>
      </div>
    </div>
  )
}

export function Dashboard({ onOpenLedger }: { onOpenLedger: (target: LedgerTarget) => void }) {
  const [warehouses, setWarehouses] = useState<Warehouse[]>([])
  const [totalProducts, setTotalProducts] = useState<number | null>(null)
  const [warehouseId, setWarehouseId] = useState('')
  const [page, setPage] = useState(0)
  const [lowStock, setLowStock] = useState<PageResponse<InventoryItem> | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<ApiError | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let cancelled = false
    Promise.all([
      api.listWarehouses({ page: 0, size: 200, sort: 'id', activeOnly: false }),
      api.listProducts({ page: 0, size: 1, sort: 'id' }),
    ])
      .then(([warehousePage, productPage]) => {
        if (cancelled) return
        setWarehouses(warehousePage.content)
        setTotalProducts(productPage.page.totalElements)
      })
      .catch((err: unknown) => {
        if (!cancelled) setError(toApiError(err))
      })
    return () => {
      cancelled = true
    }
  }, [reloadKey])

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    setError(null)
    api
      .listLowStock({
        page,
        size: PAGE_SIZE,
        sort: 'id,asc',
        warehouseId: warehouseId ? Number(warehouseId) : undefined,
      })
      .then((response) => {
        if (cancelled) return
        setLowStock(response)
      })
      .catch((err: unknown) => {
        if (!cancelled) setError(toApiError(err))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [page, warehouseId, reloadKey])

  const activeWarehouses = warehouses.filter((warehouse) => warehouse.active).length
  const items = lowStock?.content ?? []

  return (
    <div className="space-y-7">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="eyebrow">Floor overview / 01</p>
          <h1 className="mt-2 text-3xl font-semibold tracking-tight text-mist-100 sm:text-4xl">
            Low stock watch
          </h1>
          <p className="mt-2 max-w-2xl text-sm leading-relaxed text-mist-500">
            Stock sitting at or below its reorder threshold. Filter by warehouse and jump straight
            into the movement ledger for any slot.
          </p>
        </div>
        <button
          type="button"
          className="btn-ghost"
          onClick={() => setReloadKey((key) => key + 1)}
          disabled={loading}
        >
          <RefreshIcon width={15} height={15} className={loading ? 'animate-spin' : ''} />
          Refresh
        </button>
      </header>

      {error && <Alert error={error} onDismiss={() => setError(null)} />}

      <section aria-label="Inventory summary" className="grid gap-4 sm:grid-cols-3">
        <SummaryCard
          index="01"
          label="Catalog"
          value={totalProducts}
          caption="Products in the store"
          accent="bg-lime-400"
          icon={<BoxIcon width={19} height={19} />}
        />
        <SummaryCard
          index="02"
          label="Network"
          value={warehouses.length ? activeWarehouses : null}
          caption="Active warehouses"
          accent="bg-teal-400"
          icon={<WarehouseIcon width={19} height={19} />}
        />
        <SummaryCard
          index="03"
          label="Reorder"
          value={lowStock ? lowStock.page.totalElements : null}
          caption={warehouseId ? 'Low-stock slots in this warehouse' : 'Slots at or below threshold'}
          accent="bg-amber-400"
          icon={<AlertTriangleIcon width={19} height={19} />}
        />
      </section>

      <section className="panel overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-ink-700/70 px-4 py-4 sm:px-5">
          <div>
            <h2 className="text-base font-semibold text-mist-100">Reorder queue</h2>
            <p className="mt-0.5 text-xs text-mist-500">
              {lowStock
                ? `${lowStock.page.totalElements} low-stock ${lowStock.page.totalElements === 1 ? 'slot' : 'slots'}`
                : 'Loading low-stock slots'}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <label htmlFor="low-stock-warehouse" className="sr-only">
              Filter by warehouse
            </label>
            <select
              id="low-stock-warehouse"
              className="input min-w-52 py-2 text-xs"
              value={warehouseId}
              onChange={(event) => {
                setWarehouseId(event.target.value)
                setPage(0)
              }}
            >
              <option value="">All warehouses</option>
              {warehouses.map((warehouse) => (
                <option key={warehouse.id} value={warehouse.id}>
                  {warehouse.code} · {warehouse.name}
                  {warehouse.active ? '' : ' (inactive)'}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full min-w-[760px] border-collapse">
            <thead className="bg-ink-900/60">
              <tr>
                <th className="th">Product</th>
                <th className="th">Warehouse</th>
                <th className="th text-right">Available</th>
                <th className="th text-right">Reorder at</th>
                <th className="th">Level</th>
                <th className="th">Status</th>
                <th className="th text-right">Ledger</th>
              </tr>
            </thead>
            <tbody>
              {loading && items.length === 0 ? (
                <LoadingRow colSpan={7} label="Loading reorder queue…" />
              ) : items.length === 0 ? (
                <tr>
                  <td colSpan={7} className="px-4 py-14 text-center">
                    <p className="text-sm font-medium text-mist-300">Nothing needs reordering</p>
                    <p className="mt-1 text-xs text-mist-500">
                      {warehouseId
                        ? 'This warehouse has no stock at or below its threshold.'
                        : 'All inventory slots are above their reorder threshold.'}
                    </p>
                  </td>
                </tr>
              ) : (
                items.map((item) => (
                  <tr key={item.id} className="table-row">
                    <td className="td">
                      <p className="font-medium text-mist-100">{item.productName}</p>
                      <p className="num mt-0.5 text-[11px] text-mist-500">{item.productSku}</p>
                    </td>
                    <td className="td">
                      <p className="text-mist-100">{item.warehouseName}</p>
                      <p className="num mt-0.5 text-[11px] text-mist-500">{item.warehouseCode}</p>
                    </td>
                    <td className="td num text-right text-base font-semibold text-mist-100">
                      {item.availableQuantity}
                    </td>
                    <td className="td num text-right text-mist-500">{item.reorderThreshold}</td>
                    <td className="td">
                      <StockMeter item={item} />
                    </td>
                    <td className="td">
                      <StockBadge lowStock={item.lowStock} />
                    </td>
                    <td className="td text-right">
                      <button
                        type="button"
                        className="btn-mini"
                        onClick={() =>
                          onOpenLedger({
                            inventoryItemId: item.id,
                            warehouseId: item.warehouseId,
                            label: `${item.productSku} @ ${item.warehouseCode}`,
                          })
                        }
                      >
                        View ledger
                        <ArrowUpRightIcon width={13} height={13} />
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        {lowStock && (
          <Pagination page={lowStock.page} onChange={setPage} disabled={loading} />
        )}
      </section>
    </div>
  )
}
