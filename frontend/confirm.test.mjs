import { chromium } from 'playwright-core'
import assert from 'node:assert/strict'

const browser = await chromium.launch({ channel: 'chrome' })
try {
  const page = await browser.newPage()
  const me = { id: 1, displayName: 'Test', email: 'test@example.com', profileImageUrl:'https://example.com/a.png' }
  const swap = { senderId: 1, recipientId: 2, id: 72, status: 'ACCEPTED' }
  const fixtures = {
    '/api/auth/browser/refresh': { accessToken: 'fixture' },
    '/api/users/me': me,
    '/api/users/1': me,
    '/api/users/2': { id: 2, displayName: 'Sneha' },
    '/api/swap-requests/sent': [swap, {...swap,id:73,status:'PENDING'}],
    '/api/swap-requests/received': [{id:74,senderId:2,recipientId:1,status:'PENDING'}],
    '/api/swap-sessions/active': [{...swap, requestId:72,status:'IN_PROGRESS'}],
  }
  const writes = []
  await page.route('https://example.com/**', route=>route.abort())
  await page.route('**/api/**', route=>{
    const path = new URL(route.request().url()).pathname
    if (['PUT','DELETE'].includes(route.request().method())) writes.push(path)
    return route.fulfill({json:fixtures[path] || []})
  })
  page.on('dialog',()=>{ throw Error('Unexpected browser popup') })
  await page.goto('http://localhost:5173/sessions')
  const modal = page.locator('dialog[open]')
  const click = name=>page.getByRole('button',{name,exact:true}).click()
  for(const width of [1366,640,320]){
    await page.setViewportSize({width,height:650})
    await page.evaluate(dark=>document.documentElement.classList.toggle('dark',dark), width!==1366)
    await click('Complete session')
    await modal.waitFor()
    await page.waitForTimeout(220)
    assert(await modal.evaluate(el=>{
      const rect=el.getBoundingClientRect()
      return Math.abs(rect.x+rect.width/2-innerWidth/2)<2 && rect.bottom<=innerHeight && el.scrollWidth<=el.clientWidth
    }))
    await click('Keep active')
    await click('Complete session')
    await page.keyboard.press('Escape')
    await modal.waitFor({state:'hidden'})
  }
  assert.deepEqual(writes,[])
  await click('Complete session')
  await modal.getByText('Complete session',{exact:true}).click()
  await page.getByText('Session completed').waitFor()
  assert.deepEqual(writes,['/api/swap-sessions/72/complete'])
  await page.goto('http://localhost:5173/requests')
  for(const label of ['Cancel','Reject']){
    await click(label)
    await modal.waitFor()
    await page.mouse.click(3,3)
    await modal.waitFor({state:'hidden'})
  }
  await click('Profile')
  await click('Remove')
  await click('Keep photo')
  await page.getByText('Save changes').waitFor()
  assert.equal(writes.length,1)
  console.log('Passed all confirmations, responsive sizing, dismissal and single submit')
} finally { await browser.close() }
