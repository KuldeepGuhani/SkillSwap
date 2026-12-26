import React, { useEffect, useState } from 'react'
import { KeyRound, MailCheck, CircleCheck } from 'lucide-react'
import { Brand } from '../Auth'
import { accountAction, explain } from '../api'
import './account.css'

export default function AccountAction({ action }) {
  const forgot = action === 'forgot-password'
  const reset = action === 'reset-password'
  const [token] = useState(() => location.hash.slice(1))
  const [done, finish] = useState(false)
  const [busy, lock] = useState(false)
  const [error, fail] = useState('')
  useEffect(() => {
    if (token) history.replaceState(history.state, '', location.pathname)
  }, [token])
  const invalid = !forgot && !token
  const title = forgot
    ? 'Forgot your password?'
    : reset
      ? 'Choose a new password'
      : 'Verify your email'
  const success = forgot ? 'Check your inbox' : reset ? 'Password updated' : 'Email verified'
  async function submit(event) {
    event.preventDefault()
    const { email, password, confirm } = Object.fromEntries(new FormData(event.currentTarget))
    if (reset && password !== confirm) return fail('The passwords don’t match.')
    lock(true)
    fail('')
    try {
      await accountAction(action, forgot ? { email } : { token, password })
      finish(true)
    } catch (e) {
      fail(explain(e))
    } finally {
      lock(false)
    }
  }
  return (
    <main className="account-screen">
      <form onSubmit={submit} className="card">
        <Brand />
        <div className="account-icon">
          {done ? <CircleCheck /> : reset ? <KeyRound /> : <MailCheck />}
        </div>
        <h2>{invalid ? 'Open your email link' : done ? success : title}</h2>
        {invalid ? (
          <p>Use the full link from your latest SkillSwap email.</p>
        ) : done ? (
          <p>
            {forgot
              ? 'If an account exists for that email, a link will arrive shortly. It expires in 30 minutes.'
              : reset
                ? 'Sign in again with your new password.'
                : 'Your email address is confirmed.'}
          </p>
        ) : (
          <>
            {forgot ? (
              <>
                <p>Enter your account email to request a reset link.</p>
                <label>
                  Email address
                  <input name="email" type="email" autoComplete="email" required maxLength={254} />
                </label>
              </>
            ) : reset ? (
              <>
                <label>
                  New password
                  <input
                    name="password"
                    type="password"
                    autoComplete="new-password"
                    minLength={12}
                    maxLength={72}
                    placeholder="At least 12 characters"
                    required
                  />
                </label>
                <label>
                  Confirm password
                  <input name="confirm" type="password" autoComplete="new-password" required />
                </label>
              </>
            ) : (
              <p>Confirm that this email address belongs to you.</p>
            )}
            {error && <p role="alert">{error}</p>}
            <button className="primary w-full" disabled={busy}>
              {busy
                ? 'Please wait…'
                : forgot
                  ? 'Send reset link'
                  : reset
                    ? 'Reset password'
                    : 'Verify email'}
            </button>
          </>
        )}
        {(invalid || error) && reset && <a href="/forgot-password">Request another link</a>}
        <a href="/login">
          {done && !forgot && !reset ? 'Continue to SkillSwap' : 'Back to sign in'}
        </a>
      </form>
    </main>
  )
}
