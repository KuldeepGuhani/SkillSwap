// Run only against a disposable database on 8082 with the test outbox configured.
import { chromium } from 'playwright-core'
import { randomUUID } from 'node:crypto'
import { readdir, readFile } from 'node:fs/promises'
import { setTimeout as wait } from 'node:timers/promises'

const outbox = '../target/browser-mail'
const home = 'http://localhost:5174'
const email = randomUUID()+'@example.invalid'
const first = randomUUID()
const next = randomUUID()
async function follow(page,purpose) {
  for (let attempt=0;attempt<30;attempt++) {
    const files = await readdir(outbox).catch(()=>[])
    for (const file of files.filter(name=>name.startsWith(purpose+'-'))) {
      const [to,link] = (await readFile(outbox+'/'+file,'utf8')).split('\n')
      if(to===email && link?.startsWith(home+'/')) {
        await page.goto(link)
        return
      }
    }
    await wait(500)
  }
  throw Error('Expected test email missing')
}
const browser=await chromium.launch({channel:'chrome'})
try {
  const page=await browser.newPage()
  page.setDefaultTimeout(60000)
  const click=name=>page.getByRole('button',{name,exact:true}).click()
  const fill=(name,value)=>page.locator('[name='+name+']').fill(value)
  await page.goto(home)
  await click('Create an account')
  await fill('displayName','Recovery Test')
  await fill('email', email)
  await fill('password',first)
  await click('Create account')
  await page.getByText('Welcome back').waitFor()
  await fill('password', first)
  await click('Sign in')
  await page.getByText('Hi, Recovery!').waitFor()
  await follow(page,'VERIFY')
  await click('Verify email')
  await page.getByText('Email verified').waitFor()
  await page.getByText('Continue to SkillSwap').click()
  await click('Profile')
  await page.getByText('Email verified',{exact:false}).waitFor()
  await click('Close card')
  await click('Sign out')
  await page.getByText('Forgot password?').click()
  await fill('email',email)
  await click('Send reset link')
  await page.getByText('Check your inbox').waitFor()
  await follow(page,'RESET')
  await fill('password',next)
  await fill('confirm',next)
  await click('Reset password')
  await page.getByText('Password updated').waitFor()
  await page.getByText('Back to sign in').click()
  await fill('email',email)
  await fill('password',next)
  await click('Sign in')
  await page.getByText('Hi, Recovery!').waitFor()
  console.log('Verification, profile status, forgot password, reset and sign-in passed')
} finally {await browser.close()}
