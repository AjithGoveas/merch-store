export type MovementType = 'INBOUND' | 'OUTBOUND' | 'ADJUSTMENT'

export interface PageMeta {
  size: number
  number: number
  totalElements: number
  totalPages: number
}

export interface PageResponse<T> {
  content: T[]
  page: PageMeta
}

export interface Product {
  id: number
  sku: string
  name: string
  description: string | null
  category: string | null
  unitPrice: number
  createdAt: string
  updatedAt: string
}

export interface Warehouse {
  id: number
  code: string
  name: string
  location: string
  active: boolean
  createdAt: string
  updatedAt: string
}

export interface InventoryItem {
  id: number
  productId: number
  productSku: string
  productName: string
  warehouseId: number
  warehouseCode: string
  warehouseName: string
  availableQuantity: number
  reorderThreshold: number
  lowStock: boolean
  createdAt: string
  updatedAt: string
}

export interface StockMovement {
  id: number
  inventoryItemId: number
  movementType: MovementType
  quantityDelta: number
  balanceAfter: number
  referenceId: string | null
  reason: string | null
  createdAt: string
}

export interface ProductRequest {
  sku: string
  name: string
  description?: string
  category?: string
  unitPrice: number
}

export interface WarehouseRequest {
  code: string
  name: string
  location: string
  active?: boolean
}

export interface StockMovementRequest {
  productId: number
  warehouseId: number
  movementType: MovementType
  quantity: number
  reorderThreshold?: number
  referenceId?: string
  reason?: string
}

export interface LedgerTarget {
  inventoryItemId: number
  productId: number
  warehouseId: number
  label: string
  intent: 'restock' | 'ledger'
}
