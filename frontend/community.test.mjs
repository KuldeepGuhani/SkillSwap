// Use only with a disposable local database. Creates two test accounts.
import { chromium } from 'playwright-core'
import { randomUUID } from 'node:crypto'
import assert from 'node:assert/strict'
const home = 'http://localhost:15173'
const browser = await chromium.launch({ channel: 'chrome', headless: true })
const text = (p, name) => p.getByText(name, { exact: true })
const click = (p, name) => text(p, name).first().click()
const suffix = randomUUID()
async function member(name, width) {
  const p = await browser.newPage({ viewport: { width, height: 850 } })
  p.setDefaultTimeout(45000)
  p.on('pageerror', (e) => console.error(e.message))
  p.on('response', (r) => {
    if (r.status() >= 400) console.log(r.status(), r.url())
  })
  await p.goto(home, { timeout: 90000 })
  await click(p, 'Create an account')
  await p.locator('[name=displayName]').fill(name)
  await p.locator('[name=email]').fill(name + suffix + '@example.com')
  await p.locator('[name=password]').fill(suffix)
  await click(p, 'Create account')
  await p.locator('header').waitFor()
  await p.goto(home + '/feed')
  await text(p, 'New post').waitFor()
  return p
}
try {
  const a = await member('Mira', 1280)
  await a.getByLabel('Profile', { exact: true }).click()
  await a.getByRole('button', { name: 'Hindi', exact: true }).click()
  await click(a, 'Save languages')
  await text(a, 'Languages updated').waitFor()
  for (let i = 0; i < 3; i++) {
    await a.goto(home + '/sessions')
    await a.reload()
    await a.locator('header').waitFor({ timeout: 15000 })
    assert.equal(a.url(), home + '/sessions')
  }
  await a.getByLabel('Profile', { exact: true }).click()
  assert.equal(await a.getByRole('button', { name: 'Hindi', exact: true }).getAttribute('aria-pressed'), 'true')
  console.log('Language saved and three rapid reloads passed')
  await a.goto(home + '/feed')
  await click(a, 'New post')
  await a.locator('[name=content]').fill('Java ' + suffix)
  await a.locator('[name=language]').selectOption('Hindi')
  await click(a, 'Publish')
  await text(a, 'Java ' + suffix).waitFor()
  console.log('Published')
  const b = await member('Arjun', 375)
  await b.getByLabel('Filter post language').selectOption('Hindi')
  const post = b.locator('.post-card').filter({ hasText: suffix })
  await post.waitFor()
  assert(await b.evaluate(() => document.documentElement.scrollWidth <= innerWidth))
  await click(post, '0 Like')
  await text(post, '1 Liked').waitFor()
  await click(post, '0 Comments')
  await post.getByLabel('Comment', { exact: true }).fill('Great tip')
  await click(post, 'Send')
  await post.locator('.reply').waitFor()
  await a.reload()
  await a.locator('.post-card').filter({ hasText: suffix }).getByText('1 Comments').waitFor()
  console.log('Mobile like and comment')
  await click(post, 'Block')
  await b.getByRole('dialog').getByText('Block member', { exact: true }).click()
  await post.waitFor({ state: 'detached' })
  await b.getByLabel('Profile', { exact: true }).click()
  await click(b, 'Unblock')
  await post.waitFor()
  console.log('Block and unblock passed')
} finally {
  await browser.close()
}
