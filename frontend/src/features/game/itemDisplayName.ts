import type { ComposerTranslation } from 'vue-i18n'

import type { HullDefinition, ModuleDefinition } from '../../api/assets-types'

/** 将物品 ID / nameKey 解析为玩家可读名称。 */
export function itemDisplayName(
  t: ComposerTranslation,
  te: (key: string) => boolean,
  itemId: string,
  hulls: HullDefinition[] = [],
  modules: ModuleDefinition[] = [],
): string {
  const hull = hulls.find((h) => h.hullId === itemId)
  if (hull && te(hull.nameKey)) {
    return t(hull.nameKey)
  }
  const mod = modules.find((m) => m.moduleId === itemId)
  if (mod && te(mod.nameKey)) {
    return t(mod.nameKey)
  }
  const itemKey = `items.${itemId}`
  if (te(itemKey)) {
    return t(itemKey)
  }
  return t('items.fallback', { id: itemId })
}
