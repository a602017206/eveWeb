import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

import {
  ensurePilotLocation,
  fetchMassStatus,
  planRoute,
  requestTransit,
  type MassStatus,
  type RoutePlan,
  type RouteProfile,
  type TransitResult,
} from '../api/navigation-api'
import type { ShipClass } from '../api/navigation-types'

export const useNavigationStore = defineStore('navigation', () => {
  const pilotId = ref('local-pilot')
  const shipClass = ref<ShipClass>('CRUISER')
  const mass = ref(8_000_000)
  const fuelUnits = ref(100)
  const routeProfile = ref<RouteProfile>('FASTEST')
  const route = ref<RoutePlan | null>(null)
  const lastTransit = ref<TransitResult | null>(null)
  const selectedLinkMass = ref<MassStatus | null>(null)
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  const routeSummary = computed(() => {
    if (!route.value) {
      return null
    }
    return {
      hops: route.value.hops,
      fuelCost: route.value.fuelCost,
      averageSecurity: route.value.averageSecurity,
    }
  })

  async function syncLocation(systemId: string): Promise<void> {
    await ensurePilotLocation(pilotId.value, systemId)
  }

  async function loadRoute(from: string, to: string): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      route.value = await planRoute(from, to, routeProfile.value)
    } catch {
      errorCode.value = 'navigation.error.route'
      throw new Error('navigation.error.route')
    } finally {
      busy.value = false
    }
  }

  async function loadLinkMass(linkId: string): Promise<void> {
    selectedLinkMass.value = await fetchMassStatus(linkId)
  }

  async function transitFirstHop(): Promise<TransitResult> {
    if (!route.value || route.value.linkIds.length === 0) {
      throw new Error('navigation.error.noRoute')
    }
    busy.value = true
    errorCode.value = null
    try {
      const result = await requestTransit({
        pilotId: pilotId.value,
        linkId: route.value.linkIds[0],
        shipClass: shipClass.value,
        mass: mass.value,
        fuelUnits: fuelUnits.value,
      })
      lastTransit.value = result
      fuelUnits.value = result.remainingFuel
      selectedLinkMass.value = {
        linkId: result.linkId,
        remainingMass: result.remainingMass,
        capacity: selectedLinkMass.value?.capacity ?? result.remainingMass + result.consumedMass,
        ratio: selectedLinkMass.value?.capacity
          ? result.remainingMass / selectedLinkMass.value.capacity
          : 0,
        band: result.massBand,
      }
      return result
    } catch {
      errorCode.value = 'navigation.error.transit'
      throw new Error('navigation.error.transit')
    } finally {
      busy.value = false
    }
  }

  async function transitLink(linkId: string): Promise<TransitResult> {
    busy.value = true
    errorCode.value = null
    try {
      const result = await requestTransit({
        pilotId: pilotId.value,
        linkId,
        shipClass: shipClass.value,
        mass: mass.value,
        fuelUnits: fuelUnits.value,
      })
      lastTransit.value = result
      fuelUnits.value = result.remainingFuel
      return result
    } catch {
      errorCode.value = 'navigation.error.transit'
      throw new Error('navigation.error.transit')
    } finally {
      busy.value = false
    }
  }

  return {
    pilotId,
    shipClass,
    mass,
    fuelUnits,
    routeProfile,
    route,
    lastTransit,
    selectedLinkMass,
    busy,
    errorCode,
    routeSummary,
    syncLocation,
    loadRoute,
    loadLinkMass,
    transitFirstHop,
    transitLink,
  }
})
