import { useEffect, useState, type FormEvent } from 'react'
import { Package, PackagePlus, Plus, RefreshCw } from 'lucide-react'
import { api, toApiError, type ApiError } from '../api'
import { formatCurrency, formatDate } from '../format'
import type { PageResponse, Product } from '../types'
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
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
  Textarea,
} from '../components/ui'

const emptyForm = {
  sku: '',
  name: '',
  category: '',
  description: '',
  unitPrice: '',
}

export function Products() {
  const [products, setProducts] = useState<PageResponse<Product> | null>(null)
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)
  const [sort, setSort] = useState('id,asc')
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
      .listProducts({ page, size, sort })
      .then((response) => {
        if (!cancelled) setProducts(response)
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
  }, [page, size, sort, reloadKey])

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
      const created = await api.createProduct({
        sku: form.sku,
        name: form.name,
        category: form.category.trim() || undefined,
        description: form.description.trim() || undefined,
        unitPrice: form.unitPrice.trim() === '' ? 0 : Number(form.unitPrice),
      })
      setModalOpen(false)
      setNotice(`Product ${created.sku} created and ready to stock.`)
      setSort('id,desc')
      setPage(0)
      setReloadKey((key) => key + 1)
    } catch (err) {
      setFormError(toApiError(err))
    } finally {
      setSubmitting(false)
    }
  }

  const items = products?.content ?? []

  return (
    <div className="space-y-6">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="font-mono text-[10px] font-semibold tracking-[0.22em] text-lime-400/90 uppercase">
            Catalog / 02
          </p>
          <h1 className="mt-2 text-3xl font-semibold tracking-tight text-mist-100 sm:text-4xl">
            Products
          </h1>
          <p className="mt-2 max-w-2xl text-sm leading-relaxed text-mist-500">
            Browse the catalog behind every warehouse stock slot and add new products as they launch.
          </p>
        </div>
        <Button onClick={openCreate}>
          <Plus className="h-4 w-4" />
          New product
        </Button>
      </header>

      {notice && <SuccessBanner onDismiss={() => setNotice(null)}>{notice}</SuccessBanner>}
      <ProblemAlert error={error} onDismiss={() => setError(null)} />

      <Card className="overflow-hidden">
        <CardHeader className="flex flex-col gap-3 border-b border-ink-700/70 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <CardTitle>Catalog records</CardTitle>
            <CardDescription className="mt-1">
              {products ? `${products.page.totalElements} products` : 'Loading products'}
            </CardDescription>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <Label htmlFor="product-sort" className="sr-only">
              Sort products
            </Label>
            <Select
              id="product-sort"
              className="w-auto text-xs"
              value={sort}
              onChange={(event) => {
                setSort(event.target.value)
                setPage(0)
              }}
            >
              <option value="id,asc">Newest last</option>
              <option value="id,desc">Newest first</option>
              <option value="sku,asc">SKU A–Z</option>
              <option value="name,asc">Name A–Z</option>
              <option value="unitPrice,desc">Price high–low</option>
              <option value="unitPrice,asc">Price low–high</option>
            </Select>
            <Label htmlFor="product-size" className="sr-only">
              Rows per page
            </Label>
            <Select
              id="product-size"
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
              aria-label="Refresh products"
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
              <TableHead>SKU</TableHead>
              <TableHead>Product</TableHead>
              <TableHead>Category</TableHead>
              <TableHead className="text-right">Unit price</TableHead>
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
                      <Package className="h-5 w-5" />
                    </span>
                    <p className="text-sm font-medium text-mist-300">No products yet</p>
                    <p className="text-xs leading-relaxed text-mist-500">
                      Create a product so it can be stocked in a warehouse.
                    </p>
                    <Button size="sm" className="mt-2" onClick={openCreate}>
                      <PackagePlus className="h-3.5 w-3.5" />
                      Create product
                    </Button>
                  </div>
                </TableCell>
              </TableRow>
            ) : (
              items.map((product) => (
                <TableRow key={product.id}>
                  <TableCell className="font-mono text-mist-500">#{product.id}</TableCell>
                  <TableCell className="font-mono text-xs font-semibold text-lime-400">
                    {product.sku}
                  </TableCell>
                  <TableCell>
                    <p className="font-medium text-mist-100">{product.name}</p>
                    {product.description && (
                      <p className="mt-0.5 max-w-md truncate text-xs text-mist-500">
                        {product.description}
                      </p>
                    )}
                  </TableCell>
                  <TableCell>
                    {product.category ? (
                      <Badge variant="neutral" className="normal-case tracking-normal">
                        {product.category}
                      </Badge>
                    ) : (
                      <span className="text-mist-600">—</span>
                    )}
                  </TableCell>
                  <TableCell className="text-right font-mono font-medium tabular-nums text-mist-100">
                    {formatCurrency(Number(product.unitPrice))}
                  </TableCell>
                  <TableCell className="text-xs text-mist-500">
                    {formatDate(product.updatedAt)}
                  </TableCell>
                </TableRow>
              ))
            )}
          </TableBody>
        </Table>
        {products && <Pagination page={products.page} onChange={setPage} disabled={loading} />}
      </Card>

      <Dialog open={modalOpen} onOpenChange={setModalOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>New product</DialogTitle>
            <DialogDescription>
              SKU is normalized to uppercase by the API. Describe the product once; stock it per
              warehouse through stock movements.
            </DialogDescription>
          </DialogHeader>
          <form onSubmit={handleCreate} className="space-y-4">
            <ProblemAlert error={formError} onDismiss={() => setFormError(null)} />
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <Label htmlFor="product-sku">SKU</Label>
                <Input
                  id="product-sku"
                  className="font-mono uppercase"
                  placeholder="TEE-CLASSIC-BLK"
                  maxLength={64}
                  required
                  value={form.sku}
                  onChange={(event) => setForm({ ...form, sku: event.target.value })}
                />
                <p className="mt-1.5 text-[11px] text-mist-500">
                  Required, up to 64 characters, unique across the catalog.
                </p>
              </div>
              <div>
                <Label htmlFor="product-price">Unit price</Label>
                <Input
                  id="product-price"
                  className="font-mono"
                  type="number"
                  min="0.01"
                  step="0.01"
                  placeholder="24.99"
                  required
                  value={form.unitPrice}
                  onChange={(event) => setForm({ ...form, unitPrice: event.target.value })}
                />
                <p className="mt-1.5 text-[11px] text-mist-500">
                  Must be greater than 0.00.
                </p>
              </div>
            </div>
            <div>
              <Label htmlFor="product-name">Product name</Label>
              <Input
                id="product-name"
                placeholder="Classic Tee - Black"
                required
                value={form.name}
                onChange={(event) => setForm({ ...form, name: event.target.value })}
              />
            </div>
            <div>
              <Label htmlFor="product-category">
                Category <span className="tracking-normal text-mist-600 normal-case">optional</span>
              </Label>
              <Input
                id="product-category"
                placeholder="Apparel"
                value={form.category}
                onChange={(event) => setForm({ ...form, category: event.target.value })}
              />
            </div>
            <div>
              <Label htmlFor="product-description">
                Description <span className="tracking-normal text-mist-600 normal-case">optional</span>
              </Label>
              <Textarea
                id="product-description"
                placeholder="100% cotton crew neck t-shirt"
                value={form.description}
                onChange={(event) => setForm({ ...form, description: event.target.value })}
              />
            </div>
            <DialogFooter>
              <Button variant="outline" onClick={() => setModalOpen(false)}>
                Cancel
              </Button>
              <Button type="submit" disabled={submitting}>
                {submitting ? 'Creating…' : 'Create product'}
              </Button>
            </DialogFooter>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  )
}
