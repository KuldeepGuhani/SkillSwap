import React, { useEffect, useState, useRef } from 'react'
import { Link } from 'react-router-dom'
import { ArrowLeft, MessagesSquare, Send } from 'lucide-react'

import { request, explain } from './api'
import './chat.css'

function Conversation({ me, person, inbox, Avatar }) {
  const [messages, setMessages] = useState([])
  const [draft, setDraft] = useState('')
  const [sending, setSending] = useState(false)
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)
  const log = useRef(null)
  const path = '/chat/' + person.id
  useEffect(() => {
    let current = true
    async function load() {
      try {
        const list = await request(path)
        if (!current) return
        setMessages(list)
        if (list.length && inbox.unread[person.id] && !document.hidden) {
          await request(path + '/read?through=' + list.at(-1).id, 'put')
        }
      } catch (e) {
        if (current) setError(explain(e))
      }
    }
    load()
    return () => {
      current = false
    }
  }, [path, inbox.version, inbox.unread[person.id], retry])
  useEffect(() => {
    log.current.scrollTop = log.current.scrollHeight
  }, [messages.length])
  async function send(e) {
    e.preventDefault()
    if (sending || !draft.trim()) return
    setSending(true)
    setError('')
    try {
      await request(path, 'post', { body: draft.trim() })
      setDraft('')
      inbox.reload()
    } catch (e) {
      setError(explain(e))
    } finally {
      setSending(false)
    }
  }
  return (
    <section className="thread">
      <div className="thread-top">
        <Link to="/messages" aria-label="All conversations">
          <ArrowLeft size={20} />
        </Link>
        <Avatar person={person} />
        <div>
          <strong>{person.displayName}</strong>
          <br />
          <small>{inbox.live ? 'Live updates' : 'Reconnecting…'}</small>
        </div>
      </div>
      <div className="thread-log" ref={log} role="log" aria-label="Message history">
        {!messages.length && (
          <div className="chat-empty">
            <MessagesSquare />
            <h3>Start a conversation</h3>
            <p>Ask {person.displayName} when they’re free to swap skills.</p>
          </div>
        )}
        {messages.map((m) => (
          <div key={m.id} className={'bubble ' + (m.senderId === me.id ? 'outgoing' : '')}>
            <div>{m.body}</div>
            <time dateTime={m.sentAt}>
              {new Date(m.sentAt).toLocaleString(undefined, {
                dateStyle: 'medium',
                timeStyle: 'short',
              })}
            </time>
          </div>
        ))}
      </div>
      {error && (
        <div role="alert">
          {error}{' '}
          <button
            onClick={() => {
              setError('')
              setRetry((r) => r + 1)
            }}
          >
            Retry loading
          </button>
        </div>
      )}
      <form className="composer" onSubmit={send}>
        <input
          aria-label="Message"
          placeholder="Write a message…"
          autoComplete="off"
          value={draft}
          readOnly={sending}
          maxLength={2000}
          onChange={(e) => setDraft(e.target.value)}
        />
        <button className="primary" disabled={!draft.trim() || sending} aria-label="Send message">
          <Send size={18} />
        </button>
      </form>
    </section>
  )
}

export default function Chat({ data, id, inbox, Avatar }) {
  const { sent, received, me, people } = data
  const ids = new Set(
    [...sent, ...received]
      .filter((r) => r.status === 'ACCEPTED')
      .map((r) => (r.senderId === me.id ? r.recipientId : r.senderId)),
  )
  const partners = [...ids]
    .map((i) => people[i])
    .sort((a, b) => (inbox.unread[b.id] || 0) - (inbox.unread[a.id] || 0))
  const selected = partners.find((p) => String(p.id) === id)
  if (!partners.length)
    return (
      <div className="empty">
        Chat opens when a swap is accepted. <Link to="/requests">View requests →</Link>
      </div>
    )
  return (
    <div className={'chat-layout ' + (selected ? 'chat-open' : '')}>
      <section className="chat-list">
        <h3>Conversations</h3>
        {partners.map((p) => (
          <Link
            key={p.id}
            to={'/messages/' + p.id}
            aria-current={selected === p ? 'page' : undefined}
          >
            <Avatar person={p} />
            <span>{p.displayName}</span>
            {inbox.unread[p.id] > 0 && <b>{inbox.unread[p.id]}</b>}
          </Link>
        ))}
      </section>
      {selected ? (
        <Conversation key={selected.id} person={selected} me={me} inbox={inbox} Avatar={Avatar} />
      ) : (
        <div className="chat-empty">
          <MessagesSquare />
          <h3>Your messages</h3>
          <p>Choose a swap partner to open your conversation.</p>
        </div>
      )}
    </div>
  )
}
