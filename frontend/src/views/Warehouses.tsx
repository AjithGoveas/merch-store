import { useEffect, useState, type FormEvent } from 'react'
import { api, toApiError, type ApiError } from '../api'
import { formatDate } from '../format'
import type { PageResponse, Warehouse } from '../types'
import { PlusIcon, RefreshIcon } from '../components/icons'
import { ActiveBadge, Alert, LoadingRow, Modal, Notice, Pagination } from '../components/ui'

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
      setNotice(`Warehouse ${created.code} created.`)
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
          <p className="eyebrow">Network / 03</p>
          <h1 className="mt-2 text-3xl font-semibold tracking-tight text-mist-100 sm:text-4xl">
            Warehouses
          </h1>
          <p className="mt-2 max-w-2xl text-sm leading-relaxed text-mist-500">
            Physical locations holding inventory. Inactive warehouses keep their history but reject
            new stock movements.
          </p>
        </div>
        <button type="button" className="btn-primary" onClick={openCreate}>
          <PlusIcon width={16} height={16} />
          New warehouse
        </button>
      </header>

      {notice && <Notice onDismiss={() => setNotice(null)}>{notice}</Notice>}
      {error && <Alert error={error} onDismiss={() => setError(null)} />}

      <section className="panel overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-ink-700/70 px-4 py-4 sm:px-5">
          <div>
            <h2 className="text-base font-semibold text-mist-100">Warehouse network</h2>
            <p className="mt-0.5 text-xs text-mist-500">
              {warehouses ? `${warehouses.page.totalElements} warehouses` : 'Loading warehouses'}
            </p>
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
            <label htmlFor="warehouse-sort" className="sr-only">
              Sort warehouses
            </label>
            <select
              id="warehouse-sort"
              className="input w-auto py-2 text-xs"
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
            </select>
            <label htmlFor="warehouse-size" className="sr-only">
              Rows per page
            </label>
            <select
              id="warehouse-size"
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
              aria-label="Refresh warehouses"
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
                <th className="th">Code</th>
                <th className="th">Warehouse</th>
                <th className="th">Location</th>
                <th className="th">Status</th>
                <th className="th">Updated</th>
              </tr>
            </thead>
            <tbody>
              {loading && items.length === 0 ? (
                <LoadingRow colSpan={6} label="Loading warehouses…" />
              ) : items.length === 0 ? (
                <tr>
                  <td colSpan={6} className="px-4 py-14 text-center">
                    <p className="text-sm font-medium text-mist-300">No warehouses found</p>
                    <p className="mt-1 text-xs text-mist-500">
                      {activeOnly
                        ? 'No active warehouses match this filter.'
                        : 'Create a warehouse to start receiving stock.'}
                    </p>
                  </td>
                </tr>
              ) : (
                items.map((warehouse) => (
                  <tr key={warehouse.id} className="table-row">
                    <td className="td num text-mist-500">#{warehouse.id}</td>
                    <td className="td num text-xs font-semibold text-lime-400">{warehouse.code}</td>
                    <td className="td font-medium text-mist-100">{warehouse.name}</td>
                    <td className="td">{warehouse.location}</td>
                    <td className="td">
                      <ActiveBadge active={warehouse.active} />
                    </td>
                    <td className="td text-xs text-mist-500">{formatDate(warehouse.updatedAt)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        {warehouses && <Pagination page={warehouses.page} onChange={setPage} disabled={loading} />}
      </section>

      {modalOpen && (
        <Modal
          title="New warehouse"
          description="Codes are normalized to uppercase by the API."
          onClose={() => setModalOpen(false)}
        >
          <form onSubmit={handleCreate} className="space-y-4">
            {formError && <Alert error={formError} onDismiss={() => setFormError(null)} />}
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="warehouse-code" className="label">
                  Code
                </label>
                <input
                  id="warehouse-code"
                  className="input font-mono uppercase"
                  placeholder="WH-BLR-01"
                  maxLength={32}
                  required
                  value={form.code}
                  onChange={(event) => setForm({ ...form, code: event.target.value })}
                />
              </div>
              <div>
                <label htmlFor="warehouse-name" className="label">
                  Name
                </label>
                <input
                  id="warehouse-name"
                  className="input"
                  placeholder="Bengaluru Central"
                  required
                  value={form.name}
                  onChange={(event) => setForm({ ...form, name: event.target.value })}
                />
              </div>
            </div>
            <div>
              <label htmlFor="warehouse-location" className="label">
                Location
              </label>
              <input
                id="warehouse-location"
                className="input"
                placeholder="Bengaluru, KA"
                required
                value={form.location}
                onChange={(event) => setForm({ ...form, location: event.target.value })}
              />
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
            <div className="flex justify-end gap-2 border-t border-ink-700/70 pt-4">
              <button type="button" className="btn-ghost" onClick={() => setModalOpen(false)}>
                Cancel
              </button>
              <button type="submit" className="btn-primary" disabled={submitting}>
                {submitting ? 'Creating…' : 'Create warehouse'}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  )
}
