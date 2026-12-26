import axios from 'axios'

const api = axios.create({ baseURL: '/api', timeout: 15000 })
sessionStorage.removeItem('session')
let access
export function chatAuthorization() {
  return 'Bearer ' + access
}
let renewing
const windows = new BroadcastChannel('skillswap-auth')

function restart(signedOut) {
  access = null
  document.getElementById('root').hidden = true
  if (signedOut) location.replace('/login')
  else location.reload()
}

windows.onmessage = (event) => restart(event.data === 'logout')
window.addEventListener('pageshow', (event) => {
  if (event.persisted) restart(false)
})

// Serialize cookie rotation across windows. The refresh cookie stays HttpOnly.
function exclusive(fn) {
  return navigator.locks.request('skillswap-browser-login', fn)
}

function browser(action, input) {
  return api.post('/auth/browser/' + action, input, {
    adapter: 'fetch',
    fetchOptions: { keepalive: true },
    headers: { 'X-SkillSwap': 'browser' },
  })
}

export async function createAccount({ displayName, email, password }) {
  await api.post('/auth/register', { displayName, email, password })
}

export async function login({ email, password }) {
  await exclusive(async () => {
    await browser('login', { email, password })
    windows.postMessage('login')
  })
  // Keep the router's return destination in this history entry.
  location.reload()
}

export async function logout() {
  await exclusive(async () => {
    await browser('logout')
    windows.postMessage('logout')
    restart(true)
  })
}

export async function accountAction(action, input) {
  await api.post('/auth/' + action, input)
  if (action === 'reset-password') {
    access = null
    windows.postMessage('logout')
  }
}

export async function restoreSession() {
  try {
    return await exclusive(async () => {
      const { data } = await browser('refresh')
      access = data?.accessToken
      return Boolean(access)
    })
  } catch (e) {
    if (e.response?.status === 401) return false
    throw e
  }
}

export async function request(url, method = 'get', data, retry = true, responseType) {
  const previous = access
  if (!previous) throw new Error('Signed out')
  try {
    return (
      await api.request({
        url,
        method,
        data,
        responseType,
        headers: { Authorization: 'Bearer ' + previous },
      })
    ).data
  } catch (e) {
    if (!retry || e.response?.status !== 401) throw e
    if (access === previous) {
      renewing ??= restoreSession().finally(() => {
        renewing = null
      })
      if (!(await renewing)) {
        restart(true)
        throw e
      }
    }
    return request(url, method, data, false, responseType)
  }
}

export function explain(error, auth = false) {
  const invalid = error.response?.data?.invalidFields
  if (invalid?.length) return 'Please check ' + invalid.join(', ') + '.'
  if (!auth && error.response?.data?.message) return error.response.data.message
  return (
    {
      400: 'Check your details and try again.',
      401: 'Check your email and password.',
      403: 'Only the right participant can do that.',
      404: 'That item could not be found.',
      409: auth
        ? 'Email already registered. Sign in instead.'
        : 'This action is no longer available. Refresh to check the latest status.',
    }[error.response?.status] || 'Could not connect to SkillSwap. Check the backend and try again.'
  )
}

export async function loadDashboard() {
  const [community, me, catalog, skills, matches, sent, received, active, history, notices] =
    await Promise.all(
      [
        '/users/me/community',
        '/users/me',
        '/skills',
        '/users/me/skills',
        '/users/me/matches',
        '/swap-requests/sent',
        '/swap-requests/received',
        '/swap-sessions/active',
        '/swap-sessions/history',
        '/notifications',
      ].map((path) => request(path)),
    )
  const ids = new Set([
    me.id,
    ...matches.map((m) => m.id),
    ...sent.map((s) => s.recipientId),
    ...received.map((r) => r.senderId),
  ])
  const people = {}
  await Promise.all(
    [...ids].map(async (id) => {
      people[id] = await request('/users/' + id)
    }),
  )
  await Promise.all(
    matches.map(async (m) => {
      people[m.id].skills = await request('/users/' + m.id + '/skills')
    }),
  )
  const reviews = await request('/users/' + me.id + '/reviews')
  const reviewed = await request('/users/me/reviewed-sessions')
  return {
    community,
    me,
    catalog,
    skills,
    matches,
    sent,
    received,
    active,
    history,
    notices,
    people,
    reviews,
    reviewed,
  }
}
