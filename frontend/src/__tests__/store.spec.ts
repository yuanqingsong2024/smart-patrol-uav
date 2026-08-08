/**
 * @vitest-environment jsdom
 */
import { describe, it, expect } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { createApp } from 'vue'

describe('Pinia Store Tests', () => {
  beforeEach(() => {
    const pinia = createPinia()
    setActivePinia(pinia)
  })

  it('should create app with pinia', () => {
    const app = createApp({})
    expect(app).toBeDefined()
  })

  it('should have required dependencies', async () => {
    // 验证核心依赖可用
    const { createPinia } = await import('pinia')
    expect(createPinia).toBeDefined()
  })
})
