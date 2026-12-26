import React, { useEffect, useRef, useState } from 'react'
import { Newspaper, LoaderCircle, Compass, Moon, Sun } from 'lucide-react'
import { MessagesSquare } from 'lucide-react'
import Chat from './Chat'
import { useInbox } from './hooks/useInbox'

import { Navigate, NavLink, useLocation, useNavigate } from 'react-router-dom'
import {
  LayoutDashboard,
  BookOpen,
  Users,
  Inbox,
  Video,
  Star,
  Bell,
  UserRound,
  LogOut,
  RefreshCw,
  Menu,
} from 'lucide-react'
import '@fontsource-variable/manrope'
import './style.css'
import Auth, { Brand } from './Auth'
import AccountAction from './pages/AccountAction'
import { AccountLinks } from './accountLinks'
import { loadDashboard, memberCards, logout, request, restoreSession, explain } from './api'
import Page from './pages/Page'
import { MemberReviews } from './pages/Reviews'
import Avatar from './components/Avatar'
import AccountCard, { panels } from './components/AccountCard'
const pages = [
  ['', 'Dashboard', LayoutDashboard],
  ['feed', 'Learning feed', Newspaper],
  ['discover', 'Discover', Compass],
  ['skills', 'My skills', BookOpen],
  ['matches', 'Matches', Users],
  ['requests', 'Requests', Inbox],
  ['sessions', 'Sessions', Video],
  ['messages', 'Messages', MessagesSquare],
  ['reviews', 'Reviews', Star],
  ['notifications', 'Notifications', Bell],
  ['profile', 'My profile', UserRound],
]
function App() {
  const [dark, setDark] = useState(() => localStorage.getItem('skillswap.theme') === 'dark')
  useEffect(() => {
    document.documentElement.classList.toggle('dark', dark)
    localStorage.setItem('skillswap.theme', dark ? 'dark' : 'light')
  }, [dark])
  const inbox = useInbox()
  const unread = Object.values(inbox.unread).reduce((a, b) => a + b, 0)
  const [data, set] = useState(null)
  const [error, fail] = useState('')
  const [busy, lock] = useState(false)
  const [message, tell] = useState('')
  const [menu, open] = useState(false)
  const [route, id] = useLocation().pathname.slice(1).split('/')
  const page = Object.hasOwn(panels, route) ? '' : route
  const [panel, show] = useState(null)
  const navigate = useNavigate()
  useEffect(() => {
    if (Object.hasOwn(panels, route)) {
      show(route)
      navigate('/', { replace: true })
    }
  }, [route, navigate])
  function toggle(name) {
    open(false)
    show((value) => (value === name ? null : name))
  }
  function trigger(name) {
    return {
      'data-panel': name,
      'aria-haspopup': 'dialog',
      'aria-expanded': panel === name,
      'aria-controls': panel === name ? 'account-card' : undefined,
      onClick: () => toggle(name),
      disabled: !data,
    }
  }
  const revision = useRef(0)
  async function refresh() {
    const current = ++revision.current
    try {
      const dashboard = await loadDashboard()
      if (revision.current !== current) return
      set(dashboard)
      fail('')
    } catch (e) {
      if (revision.current === current) fail(explain(e))
    }
  }
  async function act(url, method, body, text) {
    if (busy) return
    revision.current++
    lock(true)
    try {
      const result = await request(url, method, body)
      const read = url.match(/^\/notifications\/(\d+)\/read$/)
      fail('')
      if (read) {
        const readAt = new Date().toISOString()
        set((d) => ({
          ...d,
          notices: d.notices.map((n) => (n.id === Number(read[1]) ? { ...n, readAt } : n)),
        }))
      } else if (url === '/users/me/languages') {
        set((d) => ({ ...d, community: { ...d.community, selected: body.languages } }))
      } else if (url === '/users/me' && result?.id === data.me.id) {
        set((d) => ({
          ...d,
          me: result,
          people: {
            ...d.people,
            [result.id]: { ...d.people[result.id], ...result },
          },
        }))
      } else if (url.includes('/users/me/skills/')) {
        const [skills, matches] = await Promise.all([
          request('/users/me/skills'),
          request('/users/me/matches'),
        ])
        const additions = await memberCards(matches.map((m) => m.id))
        set((d) => ({
          ...d,
          skills,
          matches,
          people: { ...d.people, ...additions },
        }))
      } else if (url !== '/auth/resend-verification') {
        await refresh()
      }
      tell(text)
      return true
    } catch (e) {
      fail(explain(e))
    } finally {
      lock(false)
    }
  }
  useEffect(() => {
    refresh()
  }, [])
  useEffect(() => {
    open(false)
    window.scrollTo(0, 0)
  }, [page, id])
  useEffect(() => {
    if (!message) return
    const timer = setTimeout(() => tell(''), 3000)
    return () => clearTimeout(timer)
  }, [message])
  useEffect(() => {
    if (!data || busy) return
    let alive = true
    let checking = false
    const poll = async () => {
      if (document.hidden || checking) return
      checking = true
      const current = revision.current
      try {
        const notices = await request('/notifications')
        if (
          !alive ||
          current !== revision.current ||
          JSON.stringify(notices) === JSON.stringify(data.notices)
        )
          return
        const previous = new Set(data.notices.map((n) => n.id))
        if (notices.some((n) => !previous.has(n.id) && !n.type.startsWith('POST_'))) await refresh()
        else set((d) => ({ ...d, notices }))
      } catch (e) {
        if (alive && current === revision.current) fail(explain(e))
      } finally {
        checking = false
      }
    }
    const timer = setInterval(poll, 15000)
    window.addEventListener('focus', poll)
    return () => {
      alive = false
      clearInterval(timer)
      window.removeEventListener('focus', poll)
    }
  }, [data, busy])
  const count = data?.notices.filter((n) => !n.readAt).length || 0
  return (
    <div className="app">
      {menu && <button className="shade" aria-label="Close menu" onClick={() => open(false)} />}
      <aside className={menu ? 'open' : ''}>
        <Brand />
        <nav>
          {pages.map(([path, title, Icon]) =>
            Object.hasOwn(panels, path) ? (
              <button key={path} {...trigger(path)}>
                <Icon size={19} />
                {title}
                {path === 'notifications' && count > 0 && <b>{count}</b>}
              </button>
            ) : (
              <NavLink
                end={!path}
                key={path}
                to={'/' + path}
                onClick={() => {
                  show(null)
                  open(false)
                }}
              >
                <Icon size={19} />
                {title}
                {path === 'messages' && unread > 0 && <b>{unread}</b>}
              </NavLink>
            ),
          )}
        </nav>
        <div className="mt-auto">
          <button className="plain w-full" onClick={() => setDark(!dark)}>
            {dark ? <Sun size={18} /> : <Moon size={18} />}
            {dark ? 'Light mode' : 'Dark mode'}
          </button>
          <button
            className="plain w-full"
            onClick={() =>
              logout().catch(() => fail('Could not sign out. Check your connection and try again.'))
            }
          >
            <LogOut size={18} />
            Sign out
          </button>
        </div>
      </aside>
      <header>
        <button className="plain menu" aria-label="Menu" onClick={() => open(true)}>
          <Menu />
        </button>
        <h3 className="mr-auto">{pages.find((p) => p[0] === page)?.[1] || 'Dashboard'}</h3>
        <button
          className="plain"
          aria-label="Refresh"
          title="Refresh dashboard and notifications"
          disabled={busy}
          onClick={refresh}
        >
          <RefreshCw size={18} />
        </button>
        <button
          className="plain relative"
          aria-label={'Notifications ' + count}
          {...trigger('notifications')}
        >
          <Bell size={21} />
          {count > 0 && <b>{count}</b>}
        </button>
        {data && (
          <button aria-label="Profile" {...trigger('profile')}>
            <Avatar person={data.me} />
          </button>
        )}
      </header>
      {panel && data && (
        <AccountCard
          key={panel}
          panel={panel}
          data={data}
          act={act}
          busy={busy}
          count={count}
          error={error}
          close={() => show(null)}
        />
      )}
      <main className="content">
        {error && (!panel || !data) && (
          <div role="alert">
            {error} <button onClick={refresh}>Retry</button>
          </div>
        )}
        {message && <div role="status">{message}</div>}
        <fieldset disabled={busy}>
          {data ? (
            page === 'messages' ? (
              <Chat data={data} id={id} inbox={inbox} Avatar={Avatar} />
            ) : page === 'reviews' && id && /^\d+$/.test(id) ? (
              <MemberReviews key={id} id={id} />
            ) : (
              <Page data={data} page={page} act={act} />
            )
          ) : (
            !error && (
              <div className="grid min-h-[60dvh] place-items-center text-[var(--purple)]">
                <LoaderCircle size={38} className="motion-safe:animate-spin" aria-hidden="true" />
                <span className="sr-only" role="progressbar" aria-label="Loading SkillSwap" />
              </div>
            )
          )}
        </fieldset>
      </main>
    </div>
  )
}
function isAppPath(path) {
  return (
    typeof path === 'string' &&
    (pages.some(([name]) => path === '/' + name) || /^\/(reviews|messages)\/\d+$/.test(path))
  )
}

export default function Session() {
  const { pathname, state: routeState } = useLocation()
  const [state, setState] = useState('loading')
  const [links, setLinks] = useState(null)
  useEffect(() => {
    fetch('/api/auth/account-links', { cache: 'no-store' })
      .then((response) => (response.ok ? response.json() : false))
      .then((enabled) => setLinks(enabled === true))
      .catch(() => setLinks(false))
  }, [])
  useEffect(() => {
    // A page immediately replaced by reload must not begin rotating the cookie.
    let active = true
    const timer = setTimeout(() => {
      restoreSession()
        .then((ok) => active && setState(ok ? 'signed-in' : 'guest'))
        .catch(() => active && setState('offline'))
    }, 200)
    function cancel() {
      active = false
      clearTimeout(timer)
    }
    window.addEventListener('pagehide', cancel)
    return () => {
      cancel()
      window.removeEventListener('pagehide', cancel)
    }
  }, [])
  if (['/forgot-password', '/reset-password', '/verify-email'].includes(pathname)) {
    if (links === null) return <LoaderCircle className="animate-spin" />
    if (!links) return <Navigate to="/login" replace />
    return <AccountAction key={pathname} action={pathname.slice(1)} />
  }
  if (state === 'signed-in') {
    if (isAppPath(pathname))
      return (
        <AccountLinks.Provider value={links}>
          <App />
        </AccountLinks.Provider>
      )
    const next = pathname === '/login' && isAppPath(routeState?.from) ? routeState.from : '/'
    return <Navigate to={next} replace />
  }
  if (state === 'guest') {
    if (pathname === '/login')
      return <Auth accountLinks={links} onSignedIn={() => setState('signed-in')} />
    return <Navigate to="/login" replace state={{ from: isAppPath(pathname) ? pathname : '/' }} />
  }
  return (
    <main className="grid min-h-dvh place-items-center text-[var(--purple)]">
      {state === 'loading' ? (
        <LoaderCircle
          size={38}
          className="motion-safe:animate-spin"
          aria-label="Loading SkillSwap"
        />
      ) : (
        <div role="alert">
          Could not reach SkillSwap. <button onClick={() => location.reload()}>Retry</button>
        </div>
      )}
    </main>
  )
}
