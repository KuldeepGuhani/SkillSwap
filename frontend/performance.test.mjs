// Run from frontend after npm run build. No live accounts or servers required.
import { chromium } from 'playwright-core'
import assert from 'node:assert/strict'

const browser = await chromium.launch({ channel: 'chrome', headless: true })
try {
  const p = await browser.newPage({ viewport: { width: 1100, height: 650 } })
  p.setDefaultTimeout(10000)
  const calls = []
  const me = { id: 1, displayName: 'Alex', email: 'alex@example.com' }
  const matches = Array.from({ length: 12 }, (_, i) => ({ id: i + 2, displayName: 'Peer ' + i }))
  const posts = Array.from({ length: 10 }, (_, i) => ({
    id: i + 1, displayName: 'Peer', authorId: 2, type: 'TIP', language: 'English',
    content: 'A learning tip '.repeat(50), liked: false, likeCount: 0, commentCount: 0,
    createdAt: new Date().toISOString(), imageVersion: i === 9 ? 'a' : null,
  }))
  const responses = {
    '/auth/account-links': false,
    '/auth/browser/refresh': {},
    '/auth/browser/login': { accessToken: 'test' },
    '/users/me': me,
    '/users/me/community': { languages: ['Hindi'], selected: [], blocked: [] },
    '/users/me/matches': matches,
    '/users/cards': [me, ...matches].map((member) => ({ ...member, skills: [] })),
    '/posts/feed': { posts, hasNext: false },
    '/notifications': [{ id: 3, type: 'POST_LIKED', actorName: 'Peer', requestId: 1, createdAt: new Date().toISOString() }],
  }
  await p.route('**/*', (route) => {
    const path = new URL(route.request().url()).pathname
    if (!path.startsWith('/api/')) {
      return route.fulfill({ path: path.startsWith('/assets/') ? 'dist' + path : 'dist/index.html' })
    }
    const key = path.slice(4)
    calls.push(key)
    if (key === '/users/cards') assert.equal(route.request().postDataJSON().ids.length, 13)
    return route.fulfill({ json: responses[key] ?? [] })
  })
  await p.goto('http://localhost:17234/feed')
  await p.locator('[name=email]').fill(me.email)
  await p.locator('[name=password]').fill('test-only')
  await p.getByRole('button', { name: 'Sign in', exact: true }).click()
  const first = p.locator('.post-card').first()
  await first.waitFor()
  const count = (path) => calls.filter((key) => key === path).length
  assert.equal(count('/auth/browser/refresh'), 1)
  assert.equal(count('/users/cards'), 1)
  assert.equal(count('/posts/10/image'), 0)
  await first.getByText('Like', { exact: true }).click()
  await first.getByText('Liked', { exact: true }).waitFor()
  await first.getByText('0 Comments').click()
  await first.getByLabel('Comment', { exact: true }).fill('Thanks')
  await first.getByText('Send').click()
  await first.getByText('1 Comments').waitFor()
  await p.getByLabel('Notifications 1').click()
  await p.getByText('Mark as read').click()
  await p.getByText('Marked as read').waitFor()
  assert.equal(count('/users/cards'), 1)
  assert.equal(count('/posts/feed'), 1)
  assert.equal(count('/posts/1/like'), 1)
  assert.equal(count('/posts/1/comments'), 3)
  console.log('Passed: login, batched profiles, deferred images, likes, comments and notification requests')
} finally {
  await browser.close()
}
