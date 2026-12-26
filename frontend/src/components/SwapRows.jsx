import React, { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import Avatar from '../components/Avatar'
import ConfirmAction from './ConfirmAction'
import { date, label, Empty } from './Display'
function Feedback({ session, act }) {
  return (
    <details>
      <summary>Leave a review</summary>
      <form
        onSubmit={(e) => {
          e.preventDefault()
          const { rating, feedback } = Object.fromEntries(new FormData(e.currentTarget))
          act(
            '/swap-sessions/' + session.requestId + '/reviews',
            'post',
            { rating: Number(rating), feedback },
            'Review sent',
          )
        }}
      >
        <label>
          Rating
          <select name="rating" required defaultValue="">
            <option value="" disabled>
              Select stars
            </option>
            {[5, 4, 3, 2, 1].map((n) => (
              <option key={n} value={n}>
                {'★'.repeat(n)}
              </option>
            ))}
          </select>
        </label>
        <label>
          Feedback
          <textarea name="feedback" maxLength={1000} placeholder="What helped you learn?" />
        </label>
        <button className="primary">Post review</button>
      </form>
    </details>
  )
}
export default function SwapRows({ list, group, me, people, reviewed, act }) {
  const partner = (r) => people[r.senderId === me.id ? r.recipientId : r.senderId]

  return list.length ? (
    list.map((r) => {
      const id = r.requestId || r.id
      const button = (action, title, method = 'put') => (
        <ConfirmAction
          action={action}
          className={action === 'reject' || action === 'cancel' ? 'secondary' : 'primary'}
          onConfirm={() =>
            act(
              (['start', 'complete'].includes(action) ? '/swap-sessions/' : '/swap-requests/') +
                id +
                '/' +
                action,
              method,
              null,
              {
                complete: 'Session completed',
                reject: 'Request declined',
                cancel: 'Request cancelled',
                accept: 'Request accepted',
                start: 'Session started',
              }[action],
            )
          }
        >
          {title}
        </ConfirmAction>
      )
      return (
        <article className="card" key={id}>
          <div className="row">
            <Avatar person={partner(r)} />
            <div className="mr-auto">
              <h3>{partner(r).displayName}</h3>
              <small>
                #{id} · {date(r.completedAt || r.startedAt || r.createdAt)}
              </small>
            </div>
            <span className="tag">{label(r.status)}</span>
            {r.status === 'PENDING' &&
              (r.senderId === me.id ? (
                button('cancel', 'Cancel')
              ) : (
                <>
                  {button('accept', 'Accept')}
                  {button('reject', 'Reject')}
                </>
              ))}
            {group === 'Ready' && button('start', 'Start session', 'post')}
            {(r.status === 'ACCEPTED' || r.requestId) && (
              <Link to={'/messages/' + partner(r).id}>Message</Link>
            )}
            {group === 'Active' && button('complete', 'Complete session')}
            {group === 'Requests' && r.status === 'ACCEPTED' && (
              <Link to="/sessions">Sessions →</Link>
            )}
          </div>
          {group === 'History' &&
            (reviewed.includes(id) ? (
              <small>Review submitted</small>
            ) : (
              <Feedback session={r} act={act} />
            ))}
        </article>
      )
    })
  ) : (
    <Empty>Nothing here yet.</Empty>
  )
}
