const SESSION_KEY = 'starsea.entry.session'

export interface EntryCharacter {
  id: string
  nameKey: string
  hullKey: string
  homeSystemKey: string
}

export interface EntrySession {
  callsign: string
  characterId: string | null
}

/** P0 本地占位档案；权威角色服务仍为规划。 */
export const PLACEHOLDER_CHARACTERS: EntryCharacter[] = [
  {
    id: 'char-scout-01',
    nameKey: 'entry.characters.scout.name',
    hullKey: 'entry.characters.scout.hull',
    homeSystemKey: 'entry.characters.scout.home',
  },
  {
    id: 'char-hauler-01',
    nameKey: 'entry.characters.hauler.name',
    hullKey: 'entry.characters.hauler.hull',
    homeSystemKey: 'entry.characters.hauler.home',
  },
  {
    id: 'char-miner-01',
    nameKey: 'entry.characters.miner.name',
    hullKey: 'entry.characters.miner.hull',
    homeSystemKey: 'entry.characters.miner.home',
  },
]

export function readEntrySession(): EntrySession | null {
  if (typeof sessionStorage === 'undefined') {
    return null
  }
  const raw = sessionStorage.getItem(SESSION_KEY)
  if (!raw) {
    return null
  }
  try {
    const parsed = JSON.parse(raw) as EntrySession
    if (!parsed.callsign) {
      return null
    }
    return parsed
  } catch {
    return null
  }
}

export function writeEntrySession(session: EntrySession): void {
  sessionStorage.setItem(SESSION_KEY, JSON.stringify(session))
}

export function clearEntrySession(): void {
  sessionStorage.removeItem(SESSION_KEY)
}

export function findCharacter(id: string): EntryCharacter | undefined {
  return PLACEHOLDER_CHARACTERS.find((item) => item.id === id)
}
