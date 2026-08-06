import { describe, expect, it } from 'vitest'

import { clearEntrySession, readEntrySession, writeEntrySession } from './session'

describe('entry session store', () => {
  it('round-trips a local session', () => {
    clearEntrySession()
    writeEntrySession({ callsign: '寒潮航迹', characterId: 'char-scout-01' })
    expect(readEntrySession()).toEqual({
      callsign: '寒潮航迹',
      characterId: 'char-scout-01',
    })
  })

  it('returns null for corrupt payloads', () => {
    sessionStorage.setItem('starsea.entry.session', '{bad')
    expect(readEntrySession()).toBeNull()
  })
})
