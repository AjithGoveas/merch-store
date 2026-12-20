import { useEffect, useState, type FormEvent } from 'react'
import { Plus, RefreshCw, Warehouse as WarehouseIcon } from 'lucide-react'
import { api, toApiError, type ApiError } from '../api'
import { formatDate } from '../format'
import type { PageResponse, Warehouse } from '../types'
import { ProblemAlert, SuccessBanner, TableSkeleton } from '../components/feedback'
import { Pagination } from '../components/pagination'
import {
  Badge,
  Button,
  Card,
  CardDescription,
  CardHeader,
  CardTitle,
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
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

const emptyForm = {
  code: '',
  name: '',
  location: '',
  active: true,
}

export function Warehouses() {
  const [warehouses, setWarehouses] = useState<PageResponse<Warehouse> | null>(null)
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)
  const [sort, setSort] = useState('id,asc')
  const [activeOnly, setActiveOnly] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<ApiError | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)

  const [modalOpen, setModalOpen] = useState(false)
  const [form, setForm] = useState(emptyForm)
  const [formError, setFormError] = useState<ApiError | null>(null)
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    setError(null)
    api
      .listWarehouses({ page, size, sort, activeOnly })
      .then((response) => {
        if (!cancelled) setWarehouses(response)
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
  }, [page, size, sort, activeOnly, reloadKey])

  function openCreate() {
    setForm(emptyForm)
    setFormError(null)
    setModalOpen(true)
  }

  async function handleCreate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSubmitting(true)
    setFormError(null)
    try {
      const created = await api.createWarehouse({
        code: form.code,
        name: form.name,
        location: form.location,
        active: form.active,
      })
      setModalOpen(false)
      setNotice(`Warehouse ${created.code} created and ready to receive stock.`)
      setActiveOnly(false)
      setSort('id,desc')
      setPage(0)
      setReloadKey((key) => key + 1)
    } catch (err) {
      setFormError(toApiError(err))
    } finally {
      setSubmitting(false)
    }
  }

  const items = warehouses?.content ?? []

  return (
    <div className="space-y-6">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="font-mono text-[10px] font-semibold tracking-[0.22em] text-lime-400/90 uppercase">
            Network / 03
          </p>
          <h1 className="mt-2 text-3xl font-semibold tracking-tight text-mist-100 sm:text-4xl">
            Warehouses
          </h1>
          <p className="mt-2 max-w-2xl text-sm leading-relaxed text-mist-500">
            Physical locations holding inventory. Inactive warehouses keep their history but reject
            new stock movements.
          </p>
        </div>
        <Button onClick={openCreate}>
          <Plus className="h-4 w-4" />
          New warehouse
        </Button>
      </header>

      {notice && <SuccessBanner onDismiss={() => setNotice(null)}>{notice}</SuccessBanner>}
      <ProblemAlert error={error} onDismiss={() => setError(null)} />

      <Card className="overflow-hidden">
        <CardHeader className="flex flex-col gap-3 border-b border-ink-700/70 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>Warehouse network</CardTitle>
            <CardDescription className="mt-1">
              {warehouses
                ? `${warehouses.page.totalElements} warehouses listed`
                : 'Loading warehouses'}
            </CardDescription>
          </div>
          <div className="flex flex-wrap items-center gap-3">
            <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl border border-ink-600 bg-ink-900/70 px-3 py-2 text-xs font-medium text-mist-300 transition hover:border-ink-500">
              <input
                type="checkbox"
                className="h-3.5 w-3.5 accent-lime-400"
                checked={activeOnly}
                onChange={(event) => {
                  setActiveOnly(event.target.checked)
                  setPage(0)
                }}
              />
              Active only
            </label>
            <Label htmlFor="warehouse-sort" className="sr-only">
              Sort warehouses
            </Label>
            <Select
              id="warehouse-sort"
              className="w-auto text-xs"
              value={sort}
              onChange={(event) => {
                setSort(event.target.value)
                setPage(0)
              }}
            >
              <option value="id,asc">Oldest first</option>
              <option value="id,desc">Newest first</option>
              <option value="code,asc">Code A–Z</option>
              <option value="name,asc">Name A–Z</option>
            </Select>
            <Label htmlFor="warehouse-size" className="sr-only">
              Rows per page
            </Label>
            <Select
              id="warehouse-size"
              className="w-auto text-xs"
              value={size}
              onChange={(event) => {
                setSize(Number(event.target.value))
                setPage(0)
              }}
            >
              <option value={10}>10 rows</option>
              <option value={20}>20 rows</option>
              <option value={50}>50 rows</option>
            </Select>
            <Button
              variant="outline"
              size="icon"
              aria-label="Refresh warehouses"
              onClick={() => setReloadKey((key) => key + 1)}
              disabled={loading}
            >
              <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
            </Button>
          </div>
        </CardHeader>

        <Table>
          <TableHeader>
            <TableRow className="border-t-0 hover:bg-transparent">
              <TableHead>ID</TableHead>
              <TableHead>Code</TableHead>
              <TableHead>Warehouse</TableHead>
              <TableHead>Location</TableHead>
              <TableHead>Status</TableHead>
              <TableHead>Updated</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {loading && items.length === 0 ? (
              <TableSkeleton columns={6} rows={5} />
            ) : items.length === 0 ? (
              <TableRow className="hover:bg-transparent">
                <TableCell colSpan={6} className="px-4 py-14 text-center">
                  <div className="mx-auto flex max-w-sm flex-col items-center gap-2">
                    <span className="rounded-xl border border-ink-600 bg-ink-900/70 p-2.5 text-mist-300">
                      <WarehouseIcon className="h-5 w-5" />
                    </span>
                    <p className="text-sm font-medium text-mist-300">No warehouses found</p>
                    <p className="text-xs leading-relaxed text-mist-500">
                      {activeOnly
                        ? 'No active warehouses match this filter.'
                        : 'Create a warehouse to start receiving stock.'}
                    </p>
                    <Button size="sm" className="mt-2" onClick={openCreate}>
                      <Plus className="h-3.5 w-3.5" />
                      Create warehouse
                    </Button>
                  </div>
                </TableCell>
              </TableRow>
            ) : (
              items.map((warehouse) => (
                <TableRow key={warehouse.id}>
                  <TableCell className="font-mono text-mist-500">#{warehouse.id}</TableCell>
                  <TableCell className="font-mono text-xs font-semibold text-lime-400">
                    {warehouse.code}
                  </TableCell>
                  <TableCell className="font-medium text-mist-100">{warehouse.name}</TableCell>
                  <TableCell>{warehouse.location}</TableCell>
                  <TableCell>
                    <Badge variant={warehouse.active ? 'active' : 'inactive'}>
                      <StatusDot />
                      {warehouse.active ? 'Active' : 'Inactive'}
                    </Badge>
                  </TableCell>
                  <TableCell className="text-xs text-mist-500">
                    {formatDate(warehouse.updatedAt)}
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        {warehouses && <Pagination page={warehouses.page} onChange={setPage} disabled={loading} />}
      </Card>

      <Dialog open={modalOpen} onOpenChange={setModalOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>New warehouse</DialogTitle>
            <DialogDescription>
              Codes are normalized to uppercase by the API. Active warehouses accept stock
              movements; inactive warehouses stay visible for history and reporting.
            </DialogDescription>
          </DialogHeader>
          <form onSubmit={handleCreate} className="space-y-4">
            <ProblemAlert error={formError} onDismiss={() => setFormError(null)} />
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <Label htmlFor="warehouse-code">Code</Label>
                <Input
                  id="warehouse-code"
                  className="font-mono uppercase"
                  placeholder="WH-BLR-01"
                  maxLength={32}
                  required
                  value={form.code}
                  onChange={(event) => setForm({ ...form, code: event.target.value })}
                />
                <p className="mt-1.5 text-[11px] text-mist-500">
                  Required, up to 32 characters, unique across the network.
                </p>
              </div>
              <div>
                <Label htmlFor="warehouse-name">Name</Label>
                <Input
                  id="warehouse-name"
                  placeholder="Bengaluru Central"
                  required
                  value={form.name}
                  onChange={(event) => setForm({ ...form, name: event.target.value })}
                />
                <p className="mt-1.5 text-[11px] text-mist-500">
                  Required, up to 100 characters.
                </p>
              </div>
            </div>
            <div>
              <Label htmlFor="warehouse-location">Location</Label>
              <Input
                id="warehouse-location"
                placeholder="Bengaluru, KA"
                required
                value={form.location}
                onChange={(event) => setForm({ ...form, location: event.target.value })}
              />
              <p className="mt-1.5 text-[11px] text-mist-500">
                Required, up to 255 characters.
              </p>
            </div>
            <label className="flex cursor-pointer items-start gap-3 rounded-xl border border-ink-600 bg-ink-900/60 p-3.5">
              <input
                type="checkbox"
                className="mt-0.5 h-4 w-4 accent-lime-400"
                checked={form.active}
                onChange={(event) => setForm({ ...form, active: event.target.checked })}
              />
              <span>
                <span className="block text-sm font-medium text-mist-100">Active warehouse</span>
                <span className="mt-0.5 block text-xs text-mist-500">
                  Active warehouses accept stock movements and appear in low-stock filtering.
                </span>
              </span>
            </label>
            <DialogFooter>
              <Button variant="outline" onClick={() => setModalOpen(false)}>
                Cancel
              </Button>
              <Button type="submit" disabled={submitting}>
                {submitting ? 'Creating…' : 'Create warehouse'}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  )
}
