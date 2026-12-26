import React, { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import Avatar from '../components/Avatar'
import { useRef } from 'react'
import { Bell, X } from 'lucide-react'
import { date, Empty } from './Display'
import Profile from './Profile'
const events = {
  POST_LIKED: 'liked your post',
  POST_COMMENTED: 'commented on your post',
  REQUESTED: 'sent you a swap request',
  ACCEPTED: 'accepted your request',
  REJECTED: 'declined your request',
  CANCELLED: 'cancelled a request',
  STARTED: 'started your session',
  COMPLETED: 'completed your session',
  REVIEWED: 'left you a review',
}
function Notifications({ notices, act }) {
  return notices.length ? (
    notices.map((n) => (
      <div key={n.id} className={'row card ' + (!n.readAt ? 'new' : '')}>
        <Bell size={19} />
        <div className="mr-auto">
          <b>{n.actorName}</b> {events[n.type]}
          <br />
          <small>
            {n.type.startsWith('POST_') ? 'Post' : 'Swap'} #{n.requestId} · {date(n.createdAt)}
          </small>
        </div>
        {!n.readAt && (
          <button
            className="secondary"
            onClick={() => act('/notifications/' + n.id + '/read', 'put', null, 'Marked as read')}
          >
            Mark as read
          </button>
        )}
        <Link
          to={
            n.type.startsWith('POST_')
              ? '/feed?post=' + n.requestId
              : n.type === 'REVIEWED'
                ? '/reviews'
                : ['STARTED', 'COMPLETED', 'ACCEPTED'].includes(n.type)
                  ? '/sessions'
                  : '/requests'
          }
        >
          Open →
        </Link>
      </div>
    ))
  ) : (
    <Empty>Your swap updates will appear here.</Empty>
  )
}
export const panels = { notifications: 'Notifications', profile: 'My profile' }

export default function AccountCard({ panel, data, act, busy, close, error, count }) {
  const card = useRef(null)
  useEffect(() => {
    const trigger = document.activeElement
    card.current.querySelector('button').focus({ preventScroll: true })
    function outside(e) {
      if (!card.current.contains(e.target) && !e.target.closest('[data-panel]')) close()
    }
    function escape(e) {
      if (e.key === 'Escape') {
        close()
        trigger?.focus({ preventScroll: true })
      }
    }
    document.addEventListener('pointerdown', outside)
    document.addEventListener('keydown', escape)
    return () => {
      document.removeEventListener('pointerdown', outside)
      document.removeEventListener('keydown', escape)
    }
  }, [])
  return (
    <section
      ref={card}
      role="dialog"
      id="account-card"
      aria-labelledby="card-title"
      className={'account-card ' + panel}
      onClick={(e) => {
        if (e.target.closest('a')) close()
      }}
    >
      <div className="card-heading">
        <h3 id="card-title">{panels[panel]}</h3>
        {panel === 'notifications' && <small>{count} unread</small>}
        <button className="plain" aria-label="Close card" onClick={close}>
          <X size={19} />
        </button>
      </div>
      <div className="card-body">
        {error && <div role="alert">{error}</div>}
        <fieldset disabled={busy}>
          {panel === 'profile' ? (
            <Profile community={data.community} me={data.me} act={act} />
          ) : (
            <Notifications notices={data.notices} act={act} />
          )}
        </fieldset>
      </div>
    </section>
  )
}
