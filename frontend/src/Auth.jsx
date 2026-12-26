import React, { useState } from 'react'
import {
  ArrowRight,
  ArrowRightLeft,
  Eye,
  EyeOff,
  Mail,
  LockKeyhole,
  User,
  Code2,
  Music2,
  Camera,
  Languages,
} from 'lucide-react'
import { createAccount, login, explain } from './api'

export function Brand() {
  return (
    <div className="brand">
      <span>
        <ArrowRightLeft size={23} />
      </span>
      SkillSwap
    </div>
  )
}

function Illustration() {
  return (
    <div className="art" aria-hidden="true">
      <svg viewBox="0 0 480 330" fill="none">
        <ellipse
          cx="240"
          cy="164"
          rx="206"
          ry="101"
          transform="rotate(-22 240 164)"
          stroke="#fff"
          strokeDasharray="6 8"
          opacity=".6"
        />
        <circle cx="240" cy="165" r="138" fill="#ffffff12" stroke="#ffffff48" />
        <g stroke="#221e42" strokeWidth="4" strokeLinejoin="round">
          <g transform="rotate(-10 170 165)">
            <rect x="74" y="64" width="178" height="199" rx="24" fill="#28204b" />
            <rect x="68" y="56" width="178" height="199" rx="24" fill="#c7f59f" />
            <path d="M84 253q0-62 68-62t74 62" fill="#6761ef" />
            <path d="M136 170v30q21 26 41-1v-40" fill="#b86644" />
            <path d="M122 110q-17 63 31 73t39-70" fill="#cf7953" />
            <path
              d="M119 143q-29 1-17-29-9-19 11-24 4-24 29-17 13-14 32-1 25-3 25 16 23 17-5 29l-37-9-29 20"
              fill="#29213f"
            />
            <circle cx="144" cy="136" r="13" />
            <circle cx="183" cy="136" r="13" />
            <path d="M157 136h13m-18 22q9 9 20 0" />
          </g>
          <g transform="rotate(10 319 177)">
            <rect x="242" y="90" width="178" height="199" rx="24" fill="#29213f" />
            <rect x="236" y="82" width="178" height="199" rx="24" fill="#ffbe91" />
            <path d="M264 259l8-99q3-61 57-61t56 64l13 91" fill="#29213f" />
            <path d="M249 279q4-66 74-66t76 66" fill="#ffefdc" />
            <path d="M300 196v31q19 25 44-1v-40" fill="#f99c76" />
            <path d="M284 145q-4 67 38 64t40-62l-41-26-13 24z" fill="#ffc19d" />
            <path d="M302 179q10 13 22 0m-21-19v5m25-5v5" strokeLinecap="round" />
            <circle cx="358" cy="186" r="9" fill="#ffdc62" />
          </g>
          <circle cx="238" cy="184" r="35" fill="#fff" />
          <path d="M220 176h35l-9-9m10 25h-35l9 9" strokeLinecap="round" />
        </g>
        <path
          fill="#ffde70"
          d="m312 12 6 22 22 6-22 6-6 22-6-22-22-6 22-6ZM53 209l5 15 15 5-15 5-5 15-5-15-15-5 15-5Z"
        />
      </svg>
      <Code2 />
      <Music2 />
      <Camera />
      <Languages />
    </div>
  )
}

export default function Auth({ accountLinks, onSignedIn }) {
  const [register, setRegister] = useState(false)
  const [createdEmail, setCreatedEmail] = useState('')
  const [show, setShow] = useState(false)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  async function submit(e) {
    e.preventDefault()
    if (busy) return
    setError('')
    const input = Object.fromEntries(new FormData(e.currentTarget))
    if (register && !input.displayName.trim()) return setError('Enter your name.')
    setBusy(true)
    try {
      if (register) {
        await createAccount(input)
        setCreatedEmail(input.email)
        setShow(false)
        setRegister(false)
        setBusy(false)
        return
      }
      setCreatedEmail('')
      await login(input)
      onSignedIn()
    } catch (err) {
      setError(explain(err, true))
      setBusy(false)
    }
  }
  return (
    <main className="auth">
      <section className="poster">
        <Brand />
        <div className="story">
          <Illustration />
          <h1>
            Share what you know.
            <br />
            <em>Learn what you love.</em>
          </h1>
          <p>Find someone who wants your skills and has the ones you’re looking for.</p>
        </div>
      </section>
      <section className="entry">
        <form key={register ? 'register' : 'login'} onSubmit={submit}>
          <div className="mobilebrand">
            <Brand />
          </div>
          <h2>{register ? 'Create your account' : 'Welcome back'}</h2>
          <p aria-live="polite">
            {register
              ? 'Join SkillSwap to teach and learn with others.'
              : createdEmail ? 'Account created. Enter your password to sign in.' : 'Sign in to continue your skill swaps.'}
          </p>
          {register && (
            <label>
              Display name
              <div className="field">
                <User />
                <input
                  name="displayName"
                  placeholder="Your name"
                  autoComplete="name"
                  required
                  maxLength={100}
                />
              </div>
            </label>
          )}
          <label>
            Email address
            <div className="field">
              <Mail />
              <input
                type="email"
                name="email"
                defaultValue={createdEmail}
                autoComplete="email"
                placeholder="you@example.com"
                required
              />
            </div>
          </label>
          <label>
            Password
            <div className="field">
              <LockKeyhole />
              <input
                type={show ? 'text' : 'password'}
                name="password"
                autoFocus={Boolean(createdEmail)}
                required
                minLength={register ? 12 : 1}
                autoComplete={register ? 'new-password' : 'current-password'}
                placeholder={register ? 'At least 12 characters' : 'Enter your password'}
              />
              <button
                type="button"
                className="plain"
                aria-label={show ? 'Hide password' : 'Show password'}
                onClick={() => setShow(!show)}
              >
                {show ? <EyeOff /> : <Eye />}
              </button>
            </div>
          </label>
          {!register && accountLinks && (
            <a className="forgot-link" href="/forgot-password">
              Forgot password?
            </a>
          )}
          {error && <p role="alert">{error}</p>}
          <button className="primary w-full" disabled={busy}>
            {busy ? 'Please wait…' : register ? 'Create account' : 'Sign in'}{' '}
            <ArrowRight size={18} />
          </button>
          <div className="switch">
            {register ? 'Already a member?' : 'New to SkillSwap?'}{' '}
            <button
              type="button"
              className="plain"
              disabled={busy}
              onClick={() => {
                setRegister(!register)
                setCreatedEmail('')
                setShow(false)
                setError('')
              }}
            >
              {register ? 'Sign in' : 'Create an account'}
            </button>
          </div>
        </form>
      </section>
    </main>
  )
}
