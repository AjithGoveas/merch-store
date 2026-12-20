import { useEffect, useState, type ReactNode } from 'react'
import {
  AlertTriangle,
  ArrowUpRight,
  Package,
  PackagePlus,
  RefreshCw,
  Warehouse,
} from 'lucide-react'
import { api, toApiError, type ApiError } from '../api'
import type { InventoryItem, LedgerTarget, PageResponse, Warehouse as WarehouseModel } from '../types'
import { ProblemAlert, TableSkeleton } from '../components/feedback'
import { Pagination } from '../components/pagination'
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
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

const PAGE_SIZE = 10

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
    <Card className="relative overflow-hidden">
      <div className={`absolute inset-x-0 top-0 h-0.5 ${accent}`} />
      <CardHeader className="flex flex-row items-start justify-between gap-3">
        <div>
          <p className="font-mono text-[10px] font-semibold tracking-[0.18em] text-mist-500 uppercase">
            {index} / {label}
          </p>
          <p className="mt-3 font-mono text-4xl font-semibold tracking-tight tabular-nums text-mist-100">
            {value === null ? '—' : value}
          </p>
        </div>
        <span className="rounded-xl border border-ink-600 bg-ink-900/70 p-2.5 text-mist-300">
          {icon}
        </span>
      </CardHeader>
      <CardContent className="p-5 pt-0 sm:p-6 sm:pt-0">
        <p className="text-xs text-mist-500">{caption}</p>
      </CardContent>
    </Card>
  )
}

function StockMeter({ item }: { item: InventoryItem }) {
  const threshold = Math.max(item.reorderThreshold, 1)
  const percent = Math.min(100, Math.round((item.availableQuantity / threshold) * 100))
  const empty = item.availableQuantity === 0

  return (
    <div className="flex flex-col gap-1.5">
      <div className="flex items-center gap-2.5">
        <div className="h-1.5 w-24 overflow-hidden rounded-full bg-ink-700">
          <div
            className={`h-full rounded-full ${empty ? 'bg-rose-400' : 'bg-amber-400'}`}
            style={{ width: `${percent}%` }}
          />
        </div>
        <span className="font-mono text-[10px] tabular-nums text-mist-500">{percent}%</span>
      </div>
      <span className="font-mono text-[10px] tabular-nums text-mist-500">
        {item.availableQuantity} / {item.reorderThreshold} threshold
      </span>
    </div>
  )
}

export function Dashboard({ onOpenLedger }: { onOpenLedger: (target: LedgerTarget) => void }) {
  const [warehouses, setWarehouses] = useState<WarehouseModel[]>([])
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
          <p className="font-mono text-[10px] font-semibold tracking-[0.22em] text-lime-400/90 uppercase">
            Floor overview / 01
          </p>
          <h1 className="mt-2 text-3xl font-semibold tracking-tight text-mist-100 sm:text-4xl">
            Low stock watch
          </h1>
          <p className="mt-2 max-w-2xl text-sm leading-relaxed text-mist-500">
            Track low-stock alerts across active warehouses and jump straight into replenishment.
          </p>
        </div>
        <Button
          variant="outline"
          onClick={() => setReloadKey((key) => key + 1)}
          disabled={loading}
        >
          <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
          Refresh
        </Button>
      </header>

      <ProblemAlert error={error} onDismiss={() => setError(null)} />

      <section aria-label="Inventory summary" className="grid gap-4 sm:grid-cols-3">
        <SummaryCard
          index="01"
          label="Catalog"
          value={totalProducts}
          caption="Products in the store"
          accent="bg-lime-400"
          icon={<Package className="h-5 w-5" />}
        />
        <SummaryCard
          index="02"
          label="Network"
          value={warehouses.length ? activeWarehouses : null}
          caption="Active warehouses accepting stock"
          accent="bg-teal-400"
          icon={<Warehouse className="h-5 w-5" />}
        />
        <SummaryCard
          index="03"
          label="Reorder"
          value={lowStock ? lowStock.page.totalElements : null}
          caption={warehouseId ? 'Low-stock slots in this warehouse' : 'Slots at or below threshold'}
          accent="bg-amber-400"
          icon={<AlertTriangle className="h-5 w-5" />}
        />
      </section>

      <Card className="overflow-hidden">
        <CardHeader className="flex flex-col gap-3 border-b border-ink-700/70 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>Reorder queue</CardTitle>
            <CardDescription className="mt-1">
              {lowStock
                ? `${lowStock.page.totalElements} low-stock ${
                    lowStock.page.totalElements === 1 ? 'slot' : 'slots'
                  } · stock level compares available quantity against the reorder threshold.`
                : 'Loading low-stock slots'}
            </CardDescription>
          </div>
          <div className="w-full sm:w-auto">
            <Label htmlFor="low-stock-warehouse" className="sr-only">
              Filter by warehouse
            </Label>
            <Select
              id="low-stock-warehouse"
              className="min-w-56 text-xs"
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
            </Select>
          </div>
        </CardHeader>

        <Table>
          <TableHeader>
            <TableRow className="border-t-0 hover:bg-transparent">
              <TableHead>Product</TableHead>
              <TableHead>Warehouse</TableHead>
              <TableHead className="text-right">Available</TableHead>
              <TableHead className="text-right">Reorder at</TableHead>
              <TableHead>Level</TableHead>
              <TableHead>Status</TableHead>
              <TableHead className="text-right">Actions</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {loading && items.length === 0 ? (
              <TableSkeleton columns={7} rows={5} />
            ) : items.length === 0 ? (
              <TableRow className="hover:bg-transparent">
                <TableCell colSpan={7} className="px-4 py-14 text-center">
                  <div className="mx-auto flex max-w-sm flex-col items-center gap-2">
                    <span className="rounded-xl border border-teal-400/25 bg-teal-400/10 p-2.5 text-teal-400">
                      <Package className="h-5 w-5" />
                    </span>
                    <p className="text-sm font-medium text-mist-300">Nothing needs reordering</p>
                    <p className="text-xs leading-relaxed text-mist-500">
                      {warehouseId
                        ? 'This warehouse has no stock at or below its threshold.'
                        : 'All inventory slots are above their reorder threshold.'}
                    </p>
                  </div>
                </TableCell>
              </TableRow>
            ) : (
              items.map((item) => {
                const target: LedgerTarget = {
                  inventoryItemId: item.id,
                  productId: item.productId,
                  warehouseId: item.warehouseId,
                  label: `${item.productSku} @ ${item.warehouseCode}`,
                  intent: 'ledger',
                }
                return (
                  <TableRow key={item.id}>
                    <TableCell>
                      <p className="font-medium text-mist-100">{item.productName}</p>
                      <p className="mt-0.5 font-mono text-[11px] text-mist-500">{item.productSku}</p>
                    </TableCell>
                    <TableCell>
                      <p className="text-mist-100">{item.warehouseName}</p>
                      <p className="mt-0.5 font-mono text-[11px] text-mist-500">
                        {item.warehouseCode}
                      </p>
                    </TableCell>
                    <TableCell className="text-right font-mono text-base font-semibold tabular-nums text-mist-100">
                      {item.availableQuantity}
                    </TableCell>
                    <TableCell className="text-right font-mono tabular-nums text-mist-500">
                      {item.reorderThreshold}
                    </TableCell>
                    <TableCell>
                      <StockMeter item={item} />
                    </TableCell>
                    <TableCell>
                      <Badge variant={item.lowStock ? 'low-stock' : 'healthy'}>
                        <StatusDot />
                        {item.lowStock ? 'Low stock' : 'Healthy'}
                      </Badge>
                    </TableCell>
                    <TableCell className="text-right">
                      <div className="flex justify-end gap-2">
                        <Button
                          size="sm"
                          onClick={() => onOpenLedger({ ...target, intent: 'restock' })}
                        >
                          <PackagePlus className="h-3.5 w-3.5" />
                          Restock
                        </Button>
                        <Button variant="outline" size="sm" onClick={() => onOpenLedger(target)}>
                          Ledger
                          <ArrowUpRight className="h-3.5 w-3.5" />
                        </Button>
                      </div>
                    </TableCell>
                  </TableRow>
                )
              })
            )}
          </TableBody>
        </Table>
        {lowStock && <Pagination page={lowStock.page} onChange={setPage} disabled={loading} />}
      </Card>
    </div>
  )
}
