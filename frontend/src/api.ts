import type {
  InventoryItem,
  PageResponse,
  Product,
  ProductRequest,
  StockMovement,
  StockMovementRequest,
  Warehouse,
  WarehouseRequest,
} from './types'

const API_BASE = '/api/v1'

type QueryValue = string | number | boolean | undefined | null

export class ApiError extends Error {
  title: string
  detail: string
  status: number
  fieldErrors: Record<string, string>

  constructor(
    title: string,
    detail: string,
    status: number,
    fieldErrors: Record<string, string> = {},
  ) {
    super(detail)
    this.name = 'ApiError'
    this.title = title
    this.detail = detail
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

export function toApiError(error: unknown): ApiError {
  if (error instanceof ApiError) return error
  return new ApiError(
    'Network error',
    error instanceof Error ? error.message : 'Could not reach the MerchStore API.',
    0,
  )
}

function withQuery(path: string, params: Record<string, QueryValue>): string {
  const query = new URLSearchParams()
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== '') {
      query.set(key, String(value))
    }
  }
  const serialized = query.toString()
  return serialized ? `${path}?${serialized}` : path
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value)
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response
  try {
    response = await fetch(path, init)
  } catch (error) {
    throw new ApiError(
      'Network error',
      error instanceof Error ? error.message : 'Could not reach the MerchStore API.',
      0,
    )
  }

  const raw = await response.text()
  let body: unknown
  if (raw) {
    try {
      body = JSON.parse(raw)
    } catch {
      body = raw
    }
  }

  if (!response.ok) {
    const problem = isRecord(body) ? body : {}
    const fieldErrors: Record<string, string> = {}
    if (isRecord(problem.errors)) {
      for (const [field, message] of Object.entries(problem.errors)) {
        fieldErrors[field] = String(message)
      }
    }
    throw new ApiError(
      typeof problem.title === 'string' ? problem.title : `Request failed (${response.status})`,
      typeof problem.detail === 'string' ? problem.detail : response.statusText || 'The request could not be completed.',
      response.status,
      fieldErrors,
    )
  }

  return body as T
}

function jsonBody(body: unknown): RequestInit {
  return {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  }
}

export const api = {
  listProducts(params: { page: number; size: number; sort: string }) {
    return request<PageResponse<Product>>(withQuery(`${API_BASE}/products`, params))
  },

  createProduct(body: ProductRequest) {
    return request<Product>(`${API_BASE}/products`, jsonBody(body))
  },

  listWarehouses(params: { page: number; size: number; sort: string; activeOnly?: boolean }) {
    return request<PageResponse<Warehouse>>(withQuery(`${API_BASE}/warehouses`, params))
  },

  createWarehouse(body: WarehouseRequest) {
    return request<Warehouse>(`${API_BASE}/warehouses`, jsonBody(body))
  },

  listLowStock(params: { page: number; size: number; sort: string; warehouseId?: number }) {
    return request<PageResponse<InventoryItem>>(withQuery(`${API_BASE}/inventory/low-stock`, params))
  },

  getInventoryByWarehouse(warehouseId: number) {
    return request<InventoryItem[]>(`${API_BASE}/inventory/warehouse/${warehouseId}`)
  },

  getMovementHistory(inventoryItemId: number, params: { page: number; size: number; sort: string }) {
    return request<PageResponse<StockMovement>>(
      withQuery(`${API_BASE}/inventory/${inventoryItemId}/movements`, params),
    )
  },

  recordMovement(body: StockMovementRequest) {
    return request<StockMovement>(`${API_BASE}/inventory/movements`, jsonBody(body))
  },
}
