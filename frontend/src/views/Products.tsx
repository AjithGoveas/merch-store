import { useEffect, useState, type FormEvent } from 'react'
import { ApiError, api, toApiError } from '../api'
import { formatCurrency, formatDate } from '../format'
import type { PageResponse, Product } from '../types'
import { PlusIcon, RefreshIcon } from '../components/icons'
import { Alert, LoadingRow, Modal, Notice, Pagination } from '../components/ui'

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
      setNotice(`Product ${created.sku} created.`)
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
          <p className="eyebrow">Catalog / 02</p>
          <h1 className="mt-2 text-3xl font-semibold tracking-tight text-mist-100 sm:text-4xl">
            Products
          </h1>
          <p className="mt-2 max-w-2xl text-sm leading-relaxed text-mist-500">
            The product catalog behind every warehouse stock slot and movement record.
          </p>
        </div>
        <button type="button" className="btn-primary" onClick={openCreate}>
          <PlusIcon width={16} height={16} />
          New product
        </button>
      </header>

      {notice && <Notice onDismiss={() => setNotice(null)}>{notice}</Notice>}
      {error && <Alert error={error} onDismiss={() => setError(null)} />}

      <section className="panel overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-ink-700/70 px-4 py-4 sm:px-5">
          <div>
            <h2 className="text-base font-semibold text-mist-100">Catalog records</h2>
            <p className="mt-0.5 text-xs text-mist-500">
              {products ? `${products.page.totalElements} products` : 'Loading products'}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <label htmlFor="product-sort" className="sr-only">
              Sort products
            </label>
            <select
              id="product-sort"
              className="input w-auto py-2 text-xs"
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
            </select>
            <label htmlFor="product-size" className="sr-only">
              Rows per page
            </label>
            <select
              id="product-size"
              className="input w-auto py-2 text-xs"
              value={size}
              onChange={(event) => {
                setSize(Number(event.target.value))
                setPage(0)
              }}
            >
              <option value={10}>10 rows</option>
              <option value={20}>20 rows</option>
              <option value={50}>50 rows</option>
            </select>
            <button
              type="button"
              className="btn-ghost px-2.5 py-2"
              aria-label="Refresh products"
              onClick={() => setReloadKey((key) => key + 1)}
              disabled={loading}
            >
              <RefreshIcon width={15} height={15} className={loading ? 'animate-spin' : ''} />
            </button>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full min-w-[680px] border-collapse">
            <thead className="bg-ink-900/60">
              <tr>
                <th className="th">ID</th>
                <th className="th">SKU</th>
                <th className="th">Product</th>
                <th className="th">Category</th>
                <th className="th text-right">Unit price</th>
                <th className="th">Updated</th>
              </tr>
            </thead>
            <tbody>
              {loading && items.length === 0 ? (
                <LoadingRow colSpan={6} label="Loading products…" />
              ) : items.length === 0 ? (
                <tr>
                  <td colSpan={6} className="px-4 py-14 text-center">
                    <p className="text-sm font-medium text-mist-300">No products yet</p>
                    <p className="mt-1 text-xs text-mist-500">
                      Create a product so it can be stocked in a warehouse.
                    </p>
                  </td>
                </tr>
              ) : (
                items.map((product) => (
                  <tr key={product.id} className="table-row">
                    <td className="td num text-mist-500">#{product.id}</td>
                    <td className="td num text-xs font-semibold text-lime-400">{product.sku}</td>
                    <td className="td">
                      <p className="font-medium text-mist-100">{product.name}</p>
                      {product.description && (
                        <p className="mt-0.5 max-w-md truncate text-xs text-mist-500">
                          {product.description}
                        </p>
                      )}
                    </td>
                    <td className="td">
                      {product.category ? (
                        <span className="rounded-md border border-ink-600 bg-ink-900/70 px-2 py-1 text-xs text-mist-300">
                          {product.category}
                        </span>
                      ) : (
                        <span className="text-mist-600">—</span>
                      )}
                    </td>
                    <td className="td num text-right font-medium text-mist-100">
                      {formatCurrency(Number(product.unitPrice))}
                    </td>
                    <td className="td text-xs text-mist-500">{formatDate(product.updatedAt)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        {products && <Pagination page={products.page} onChange={setPage} disabled={loading} />}
      </section>

      {modalOpen && (
        <Modal
          title="New product"
          description="SKU is normalized to uppercase by the API."
          onClose={() => setModalOpen(false)}
        >
          <form onSubmit={handleCreate} className="space-y-4">
            {formError && <Alert error={formError} onDismiss={() => setFormError(null)} />}
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="product-sku" className="label">
                  SKU
                </label>
                <input
                  id="product-sku"
                  className="input font-mono uppercase"
                  placeholder="TEE-CLASSIC-BLK"
                  maxLength={64}
                  required
                  value={form.sku}
                  onChange={(event) => setForm({ ...form, sku: event.target.value })}
                />
              </div>
              <div>
                <label htmlFor="product-price" className="label">
                  Unit price
                </label>
                <input
                  id="product-price"
                  className="input num"
                  type="number"
                  min="0.01"
                  step="0.01"
                  placeholder="24.99"
                  required
                  value={form.unitPrice}
                  onChange={(event) => setForm({ ...form, unitPrice: event.target.value })}
                />
              </div>
            </div>
            <div>
              <label htmlFor="product-name" className="label">
                Product name
              </label>
              <input
                id="product-name"
                className="input"
                placeholder="Classic Tee - Black"
                required
                value={form.name}
                onChange={(event) => setForm({ ...form, name: event.target.value })}
              />
            </div>
            <div>
              <label htmlFor="product-category" className="label">
                Category <span className="normal-case tracking-normal text-mist-600">optional</span>
              </label>
              <input
                id="product-category"
                className="input"
                placeholder="Apparel"
                value={form.category}
                onChange={(event) => setForm({ ...form, category: event.target.value })}
              />
            </div>
            <div>
              <label htmlFor="product-description" className="label">
                Description <span className="normal-case tracking-normal text-mist-600">optional</span>
              </label>
              <textarea
                id="product-description"
                className="input min-h-20 resize-y"
                placeholder="100% cotton crew neck t-shirt"
                value={form.description}
                onChange={(event) => setForm({ ...form, description: event.target.value })}
              />
            </div>
            <div className="flex justify-end gap-2 border-t border-ink-700/70 pt-4">
              <button type="button" className="btn-ghost" onClick={() => setModalOpen(false)}>
                Cancel
              </button>
              <button type="submit" className="btn-primary" disabled={submitting}>
                {submitting ? 'Creating…' : 'Create product'}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  )
}
