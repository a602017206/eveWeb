export type SlotType = 'HIGH' | 'MID' | 'LOW' | 'RIG'

export interface DefenseProfile {
  shieldHp: number
  armorHp: number
  structureHp: number
  emResist: number
  thermalResist: number
  kineticResist: number
  explosiveResist: number
}

export interface HullDefinition {
  hullId: string
  nameKey: string
  civilization: string
  shipClass: string
  role: string
  highSlots: number
  midSlots: number
  lowSlots: number
  rigSlots: number
  powerGrid: number
  cpu: number
  cargoCapacity: number
  mass: number
  insuranceBaseline: number
  blueprintId: string
  defenseProfile: DefenseProfile
  requiredSkills: string[]
}

export interface ModuleDefinition {
  moduleId: string
  nameKey: string
  slotType: SlotType
  powerGrid: number
  cpu: number
  blueprintId: string
  defenseProfile: DefenseProfile
  requiredSkills: string[]
}

export interface InventoryStack {
  ownerId: string
  containerId: string
  itemId: string
  quantity: number
  blueprintOrConfigId: string
}

export interface FittedModule {
  moduleId: string
  slotType: SlotType
  slotIndex: number
  blueprintId: string
}

export interface FittedShip {
  ownerId: string
  shipInstanceId: string
  hullId: string
  modules: FittedModule[]
  usedPowerGrid: number
  usedCpu: number
}
