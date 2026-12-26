import {chromium} from 'playwright-core'
import assert from 'node:assert/strict'

const browser=await chromium.launch({channel:'chrome',headless:true})
try {
  const page=await browser.newPage()
  page.setDefaultTimeout(30000)
  page.setDefaultNavigationTimeout(60000)
  const me={id:1,displayName:'Test member',email:'verylongaddressfortestingnarrowmobilelayouts@example.com'}
  const inbox=Array.from({length:14},(_,i)=>({id:i+1,requestId:i+1,type:'REQUESTED',actorName:'Another member',createdAt:new Date(),readAt:null}))
  await page.route('**/api/**',async route=>{
    const req=route.request()
    const path=new URL(req.url()).pathname
    if(path==='/api/auth/browser/refresh')return route.fulfill({json:{accessToken:'fixture'}})
    if(path==='/api/users/me'&&req.method()==='PUT')Object.assign(me,req.postDataJSON())
    if(path.endsWith('/read'))inbox[0].readAt=new Date()
    await route.fulfill({json:path==='/api/notifications'?inbox:['/api/users/me','/api/users/1'].includes(path)?me:[]})
  })
  await page.goto('http://localhost:5173/skills')
  const dialog=page.getByRole('dialog')
  const bell=page.locator('header [data-panel=notifications]')
  const profile=page.locator('header [data-panel=profile]')
  async function check(){
    await dialog.waitFor()
    assert.equal(new URL(page.url()).pathname,'/skills')
    assert(await dialog.evaluate(el=>{
      const r=el.getBoundingClientRect()
      const body=el.querySelector('.card-body')
      return r.left>=0 && r.right<=innerWidth && r.bottom<=innerHeight &&
        body.scrollWidth<=body.clientWidth+1 && document.documentElement.scrollWidth<=innerWidth
    }))
  }
  for(const [width,height] of [[1440,900],[900,650],[768,1024],[390,844],[320,568],[667,375]]){
    await page.setViewportSize({width,height})
    await bell.click()
    await check()
    await dialog.getByText('Mark as read').last().scrollIntoViewIfNeeded()
    await check()
    await profile.click()
    await dialog.locator('form').waitFor()
    await check()
    await dialog.getByText('Save changes').scrollIntoViewIfNeeded()
    await check()
    await page.keyboard.press('Escape')
    await dialog.waitFor({state:'hidden'})
    await profile.click()
    await page.locator('header h3').click()
    await dialog.waitFor({state:'hidden'})
    console.log('Passed',width,height)
  }
  await bell.click()
  await dialog.getByText('Mark as read').first().click()
  await dialog.getByText('13 unread').waitFor()
  await dialog.getByLabel('Close card').click()
  await page.getByRole('button',{name:'Menu',exact:true}).click()
  await page.locator('nav [data-panel=profile]').click()
  await dialog.locator('[name=location]').fill('Delhi')
  await dialog.getByText('Save changes').click()
  await page.getByText('Profile saved').waitFor()
  assert.equal(me.location,'Delhi')
  await page.goto('http://localhost:5173/notifications')
  await dialog.getByText('13 unread').waitFor()
  console.log('Passed read, edit, sidebar and direct link')
} finally {await browser.close()}
