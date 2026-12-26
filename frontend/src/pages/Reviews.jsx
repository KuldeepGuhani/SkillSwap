import React, { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import Avatar from '../components/Avatar'
import { Rating, Empty, date } from '../components/Display'
import { request } from '../api'
export function Reviews({ mine, reviews }) {
  return (
    <>
      <h2>
        {mine.displayName} · <Rating person={mine} />
      </h2>
      {reviews.length ? (
        reviews.map((r) => (
          <article className="card" key={r.id}>
            <div className="row">
              <strong>{r.reviewerName}</strong>
              <span className="text-amber-600">{'★'.repeat(r.rating)}</span>
              <small>{date(r.createdAt)}</small>
            </div>
            <p>{r.feedback}</p>
          </article>
        ))
      ) : (
        <Empty>No reviews yet. Complete a session to exchange feedback.</Empty>
      )}
    </>
  )
}
export function MemberReviews({ id }) {
  const [value, set] = useState()
  useEffect(() => {
    Promise.all([
      request('/users/' + id),
      request('/users/' + id + '/reviews'),
      request('/users/' + id + '/skills'),
    ])
      .then(set)
      .catch(() => set(false))
  }, [id])
  return value ? (
    <>
      <section className="card">
        <div className="row">
          <Avatar person={value[0]} />
          <h3>{value[0].displayName}</h3>
        </div>
        <p>{value[0].location}</p>
        <p>{value[0].bio}</p>
        <div className="row mt-4">
          {value[2].map((s) => (
            <span key={s.skillId + s.direction} className={'tag ' + s.direction}>
              {s.direction === 'TEACH' ? 'Teaches' : 'Learning'} {s.name}
            </span>
          ))}
        </div>
      </section>
      <Reviews mine={value[0]} reviews={value[1]} />
    </>
  ) : (
    <p>{value === false ? 'Reviews unavailable.' : 'Loading…'}</p>
  )
}
