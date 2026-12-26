// Run against Vite on 5174 with a disposable backend and database.
import {chromium} from 'playwright-core'
import {randomUUID} from 'node:crypto'
import assert from 'node:assert/strict'

const home='http://localhost:5174'
const browser=await chromium.launch({channel:'chrome'})
try {
  const profile=await browser.newContext()
  const main=await profile.newPage()
  const email=randomUUID()+'@example.com'
  const password=randomUUID()
  const fill=async page=>{
    await page.locator('[name=email]').fill(email)
    await page.locator('[name=password]').fill(password)
  }
  await main.goto(home)
  await main.getByText('Create an account').click()
  await main.locator('[name=displayName]').fill('Tester')
  await fill(main)
  await main.getByText('Create account',{exact:true}).click()
  await main.getByText('Welcome back').waitFor()
  await fill(main)
  await main.getByRole('button',{name:'Sign in',exact:true}).click()
  await main.getByText('Hi, Tester!').waitFor()
  const dashboard=await profile.newPage()
  const sessions=await profile.newPage()
  await Promise.all([dashboard.goto(home),sessions.goto(home+'/sessions')])
  await dashboard.getByText('Hi, Tester!').waitFor()
  await sessions.getByText('Ready to start').waitFor()
  await Promise.all([main.reload(),dashboard.reload(),sessions.reload()])
  await sessions.getByText('Ready to start').waitFor()
  await dashboard.getByText('Hi, Tester!').waitFor()
  console.log('Shared login and concurrent reload passed')
  const isolated=await browser.newPage()
  await isolated.goto(home+'/sessions')
  await isolated.getByText('Welcome back').waitFor()
  assert.equal(isolated.url(),home+'/login')
  await main.getByText('Matches',{exact:true}).first().click()
  await main.getByText('Sign out').click()
  for(const page of [main,dashboard,sessions]) await page.getByText('Welcome back').waitFor()
  await main.goBack()
  await main.getByText('Welcome back').waitFor()
  console.log('Separate profile, logout and Back passed')
  await sessions.goto(home+'/sessions')
  await sessions.getByText('Welcome back').waitFor()
  assert.equal(sessions.url(),home+'/login')
  await fill(sessions)
  await sessions.getByRole('button',{name:'Sign in',exact:true}).click()
  await sessions.getByText('Ready to start').waitFor()
  assert.equal(sessions.url(),home+'/sessions')
  await dashboard.getByText('Hi, Tester!').waitFor()
  console.log('Direct-link login and synchronized sign-in passed')
} finally {await browser.close()}
