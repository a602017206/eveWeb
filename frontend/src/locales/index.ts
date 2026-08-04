import { createI18n } from 'vue-i18n'

import enUS from './en-US'
import zhCN from './zh-CN'

/** 所有玩家可见文案的唯一来源；新增语言必须先满足同一键集合。 */
export const messages = {
  'zh-CN': zhCN,
  'en-US': enUS,
}

/** 将嵌套消息对象展平为领域键，供测试阻止任一语言漏译。 */
export function localeMessageKeys(messages: Record<string, unknown>, prefix = ''): string[] {
  return Object.entries(messages).flatMap(([key, value]) => {
    const path = prefix ? `${prefix}.${key}` : key
    return typeof value === 'object' && value !== null ? localeMessageKeys(value as Record<string, unknown>, path) : [path]
  }).sort()
}

export function createStarseaI18n() {
  return createI18n({
    legacy: false,
    locale: 'zh-CN',
    fallbackLocale: 'en-US',
    messages,
  })
}
