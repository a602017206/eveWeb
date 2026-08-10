import type {
  FittedShip,
  HullDefinition,
  InventoryStack,
  ModuleDefinition,
  SlotType,
} from './assets-types'

export async function fetchHullCatalog(fetcher: typeof fetch = fetch): Promise<HullDefinition[]> {
  const response = await fetcher('/api/v1/assets/catalog/hulls')
  if (!response.ok) {
    throw new Error(`hulls_failed:${response.status}`)
  }
  return (await response.json()) as HullDefinition[]
}

export async function fetchModuleCatalog(fetcher: typeof fetch = fetch): Promise<ModuleDefinition[]> {
  const response = await fetcher('/api/v1/assets/catalog/modules')
  if (!response.ok) {
    throw new Error(`modules_failed:${response.status}`)
  }
  return (await response.json()) as ModuleDefinition[]
}

export async function fetchInventory(ownerId: string, fetcher: typeof fetch = fetch): Promise<InventoryStack[]> {
  const response = await fetcher(`/api/v1/assets/inventory/${encodeURIComponent(ownerId)}`)
  if (!response.ok) {
    throw new Error(`inventory_failed:${response.status}`)
  }
  return (await response.json()) as InventoryStack[]
}

export async function depositItem(
  input: {
    ownerId: string
    containerId: string
    itemId: string
    quantity: number
    blueprintOrConfigId: string
  },
  fetcher: typeof fetch = fetch,
): Promise<void> {
  const response = await fetcher('/api/v1/assets/inventory/deposit', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(input),
  })
  if (!response.ok) {
    throw new Error(`deposit_failed:${response.status}`)
  }
}

export async function fitModule(
  shipInstanceId: string,
  input: {
    ownerId: string
    hullId: string
    moduleId: string
    slotType: SlotType
    slotIndex: number
    skills: string[]
  },
  fetcher: typeof fetch = fetch,
): Promise<FittedShip> {
  const response = await fetcher(`/api/v1/assets/ships/${encodeURIComponent(shipInstanceId)}/fit`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(input),
  })
  if (!response.ok) {
    throw new Error(`fit_failed:${response.status}`)
  }
  return (await response.json()) as FittedShip
}

export async function unfitModule(
  shipInstanceId: string,
  input: {
    ownerId: string
    slotType: SlotType
    slotIndex: number
  },
  fetcher: typeof fetch = fetch,
): Promise<FittedShip> {
  const response = await fetcher(`/api/v1/assets/ships/${encodeURIComponent(shipInstanceId)}/unfit`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(input),
  })
  if (!response.ok) {
    throw new Error(`unfit_failed:${response.status}`)
  }
  return (await response.json()) as FittedShip
}

export async function transferItem(
  input: {
    ownerId: string
    fromContainer: string
    toContainer: string
    itemId: string
    quantity: number
  },
  fetcher: typeof fetch = fetch,
): Promise<void> {
  const response = await fetcher('/api/v1/assets/inventory/transfer', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(input),
  })
  if (!response.ok) {
    throw new Error(`transfer_failed:${response.status}`)
  }
}
