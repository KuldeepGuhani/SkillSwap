import { useState, useEffect } from 'react'
import { Client } from '@stomp/stompjs'
import { request, chatAuthorization } from '../api'
export function useInbox() {
  const [unread, setUnread] = useState({})
  const [version, setVersion] = useState(0)
  const [live, setLive] = useState(false)
  useEffect(() => {
    let alive = true,
      sequence = 0
    async function update() {
      const current = ++sequence
      if (!alive) return
      setVersion((v) => v + 1)
      try {
        const counts = await request('/chat/unread')
        if (alive && current === sequence)
          setUnread(Object.fromEntries(counts.map((c) => [c.partnerId, c.count])))
      } catch {
        /* Retry on reconnect or the next poll. */
      }
    }
    const socket = new Client({
      brokerURL:
        (location.protocol === 'https:' ? 'wss://' : 'ws://') + location.host + '/api/chat-socket',
      reconnectDelay: 5000,
      beforeConnect: async () => {
        socket.connectHeaders = { Authorization: chatAuthorization() }
      },
      onConnect: () => {
        socket.subscribe('/user/queue/chat', update)
        setLive(true)
        update()
      },
      onWebSocketClose: () => {
        if (alive) setLive(false)
      },
    })
    socket.activate()
    update()
    const timer = setInterval(() => {
      if (!document.hidden) update()
    }, 30000)
    window.addEventListener('focus', update)
    return () => {
      alive = false
      socket.deactivate()
      clearInterval(timer)
      window.removeEventListener('focus', update)
    }
  }, [])
  return { unread, version, live, reload: () => setVersion((v) => v + 1) }
}
