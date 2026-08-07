export type DamageType = 'EM' | 'THERMAL' | 'KINETIC' | 'EXPLOSIVE'
export type CombatRange = 'LONG' | 'MEDIUM' | 'CLOSE'
export type CombatIntent = 'SUPPRESS' | 'DEFEND' | 'EVACUATE'
export type ModuleRole = 'WEAPON' | 'TACKLE' | 'DEFENSE' | 'UTILITY'

export interface CombatantSnapshot {
  id: string
  capacitor: number
  heat: number
  evacuateProgress: number
  shieldHp: number
  armorHp: number
  structureHp: number
}

export interface CombatResult {
  commandId: string
  attacker: CombatantSnapshot
  defender: CombatantSnapshot
  log: string[]
  modulesActivated: string[]
  loot: string[]
  insurancePayout: number
  destroyed: boolean
}
