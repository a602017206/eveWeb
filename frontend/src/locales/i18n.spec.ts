import { describe, expect, it } from 'vitest'

import { createStarseaI18n, localeMessageKeys, messages } from './index'

describe('localization baseline', () => {
  it('keeps zh-CN and en-US keys identical', () => {
    expect(localeMessageKeys(messages['zh-CN'])).toEqual(localeMessageKeys(messages['en-US']))
  })

  it('uses Chinese as the default locale', () => {
    expect(createStarseaI18n().global.locale.value).toBe('zh-CN')
    expect(createStarseaI18n().global.t('app.title')).toBe('星海纪元')
  })
})
