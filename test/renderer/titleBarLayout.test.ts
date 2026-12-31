import { describe, expect, it } from 'vitest'
import { read, stripComments } from '../sourceGuard'

const css = stripComments(read('src/renderer/src/features/layout/TitleBar.module.css'))
const tsx = stripComments(read('src/renderer/src/features/layout/TitleBar.tsx'))

function rule(selector: string): string {
  const escaped = selector.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  return css.match(new RegExp(`${escaped}\\s*\\{([^}]*)\\}`))?.[1] ?? ''
}

describe('标题栏拖拽区布局', () => {
  it('标签少时按内容宽度留出拖拽区，标签多时允许收缩并横向滚动', () => {
    const tabStrip = rule('.tabStrip')
    expect(tabStrip).toMatch(/flex:\s*0\s+1\s+auto/)
    expect(tabStrip).not.toMatch(/flex:\s*none/)
    expect(tabStrip).toMatch(/min-width:\s*0/)
    expect(tabStrip).toMatch(/overflow-x:\s*auto/)

    const dragGap = rule('.dragGap')
    expect(dragGap).toMatch(/flex:\s*1\s+0\s+8px/)
    expect(dragGap).toMatch(/-webkit-app-region:\s*drag/)
  })

  it('拖拽区位于标签区之后，占用剩余空白', () => {
    expect(tsx.indexOf('styles.tabStrip')).toBeGreaterThan(-1)
    expect(tsx.indexOf('styles.dragGap')).toBeGreaterThan(tsx.indexOf('styles.tabStrip'))
  })
})
