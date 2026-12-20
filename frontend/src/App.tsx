import { useState } from 'react'
import {
  AlertTriangle,
  ArrowLeftRight,
  Package,
  Warehouse,
  type LucideIcon,
} from 'lucide-react'
import type { LedgerTarget } from './types'
import { Dashboard } from './views/Dashboard'
import { Movements } from './views/Movements'
import { Products } from './views/Products'
import { Warehouses } from './views/Warehouses'

type View = 'low-stock' | 'products' | 'warehouses' | 'movements'

interface NavItem {
  id: View
  index: string
  label: string
  icon: LucideIcon
}

const navItems: NavItem[] = [
  { id: 'low-stock', index: '01', label: 'Low stock', icon: AlertTriangle },
  { id: 'products', index: '02', label: 'Products', icon: Package },
  { id: 'warehouses', index: '03', label: 'Warehouses', icon: Warehouse },
  { id: 'movements', index: '04', label: 'Stock movements', icon: ArrowLeftRight },
]

export default function App() {
  const [view, setView] = useState<View>('low-stock')
  const [ledgerTarget, setLedgerTarget] = useState<LedgerTarget | null>(null)

  function openLedger(target: LedgerTarget) {
    setLedgerTarget(target)
    setView('movements')
  }

  return (
    <div className="min-h-screen">
      <aside className="fixed inset-y-0 left-0 z-40 hidden w-64 flex-col border-r border-ink-700/80 bg-ink-900/90 backdrop-blur-md lg:flex">
        <div className="flex items-center gap-3 px-6 py-7">
          <div className="grid h-10 w-10 shrink-0 place-items-center rounded-xl bg-lime-400 font-mono text-sm font-bold text-ink-950 shadow-[0_0_24px_-4px_rgba(195,242,92,0.6)]">
            MS
          </div>
          <div>
            <p className="text-sm font-semibold tracking-[0.16em] text-mist-100">MERCHSTORE</p>
            <p className="mt-0.5 font-mono text-[9px] tracking-[0.2em] text-mist-500 uppercase">
              Inventory control
            </p>
          </div>
        </div>

        <div className="px-4">
          <p className="px-3 pb-2 font-mono text-[9px] font-semibold tracking-[0.22em] text-mist-600 uppercase">
            Workspace
          </p>
          <nav aria-label="Primary" className="space-y-1">
            {navItems.map((item) => {
              const Icon = item.icon
              const active = view === item.id
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    setLedgerTarget(null)
                    setView(item.id)
                  }}
                  aria-current={active ? 'page' : undefined}
                  className={`group flex w-full items-center gap-3 rounded-xl border px-3 py-2.5 text-left text-sm transition ${
                    active
                      ? 'border-lime-400/25 bg-lime-400/10 font-medium text-lime-300'
                      : 'border-transparent text-mist-300 hover:bg-ink-800 hover:text-mist-100'
                  }`}
                >
                  <Icon
                    className={`h-4 w-4 ${
                      active ? 'text-lime-400' : 'text-mist-500 group-hover:text-mist-300'
                    }`}
                  />
                  <span className="flex-1">{item.label}</span>
                  <span
                    className={`font-mono text-[9px] tabular-nums ${
                      active ? 'text-lime-400/80' : 'text-mist-600'
                    }`}
                  >
                    {item.index}
                  </span>
                </button>
              )
            })}
          </nav>
        </div>

        <div className="mt-auto p-4">
          <div className="rounded-xl border border-ink-700 bg-ink-950/50 p-4">
            <p className="font-mono text-[9px] font-semibold tracking-[0.2em] text-mist-500 uppercase">
              Engine
            </p>
            <dl className="mt-3 space-y-2 font-mono text-[10px]">
              <div className="flex items-center justify-between gap-2">
                <dt className="text-mist-600">API</dt>
                <dd className="text-mist-300">/api/v1</dd>
              </div>
              <div className="flex items-center justify-between gap-2">
                <dt className="text-mist-600">Paging</dt>
                <dd className="text-mist-300">VIA_DTO</dd>
              </div>
              <div className="flex items-center justify-between gap-2">
                <dt className="text-mist-600">Errors</dt>
                <dd className="text-mist-300">RFC 9457</dd>
              </div>
              <div className="flex items-center justify-between gap-2">
                <dt className="text-mist-600">Stock lock</dt>
                <dd className="text-lime-400">ACID</dd>
              </div>
            </dl>
          </div>
        </div>
      </aside>

      <div className="lg:pl-64">
        <header className="sticky top-0 z-30 border-b border-ink-700/80 bg-ink-900/90 backdrop-blur-md lg:hidden">
          <div className="flex items-center gap-3 px-4 pt-4 pb-3">
            <div className="grid h-8 w-8 shrink-0 place-items-center rounded-lg bg-lime-400 font-mono text-xs font-bold text-ink-950">
              MS
            </div>
            <div>
              <p className="text-xs font-semibold tracking-[0.16em] text-mist-100">MERCHSTORE</p>
              <p className="font-mono text-[8px] tracking-[0.2em] text-mist-500 uppercase">
                Inventory control
              </p>
            </div>
          </div>
          <nav aria-label="Primary mobile" className="flex gap-1 overflow-x-auto px-3 pb-3">
            {navItems.map((item) => {
              const Icon = item.icon
              const active = view === item.id
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    setLedgerTarget(null)
                    setView(item.id)
                  }}
                  aria-current={active ? 'page' : undefined}
                  className={`inline-flex shrink-0 items-center gap-1.5 rounded-lg border px-2.5 py-1.5 text-xs font-medium transition ${
                    active
                      ? 'border-lime-400/25 bg-lime-400/10 text-lime-300'
                      : 'border-transparent text-mist-300 hover:bg-ink-800'
                  }`}
                >
                  <Icon className="h-3.5 w-3.5" />
                  {item.label}
                </button>
              )
            })}
          </nav>
        </header>

        <main className="mx-auto max-w-[1440px] px-4 py-6 sm:px-6 lg:px-10 lg:py-10">
          {view === 'low-stock' && <Dashboard onOpenLedger={openLedger} />}
          {view === 'products' && <Products />}
          {view === 'warehouses' && <Warehouses />}
          {view === 'movements' && <Movements target={ledgerTarget} />}
        </main>
      </div>
    </div>
  )
}
