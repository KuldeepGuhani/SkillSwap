import React, { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import Avatar from '../components/Avatar'
import { ArrowUpRight } from 'lucide-react'
import { Rating, Empty } from '../components/Display'
export default function Matches({ data, page, act }) {
  const { me, people, matches, sent, received } = data
  const partner = (r) => people[r.senderId === me.id ? r.recipientId : r.senderId]
  const matchCards = (
    <div className="cards">
      {(page ? matches : matches.slice(0, 3)).map(({ id }) => {
        const member = people[id]
        const shared = (direction) =>
          member.skills
            .filter(
              (s) =>
                s.direction === direction &&
                data.skills.some((m) => m.skillId === s.skillId && m.direction !== direction),
            )
            .map((s) => s.name)
            .join(', ')
        const waiting = [...sent, ...received].find(
          (r) => partner(r).id === id && r.status === 'PENDING',
        )
        return (
          <article key={id} className="card match">
            <div className="row">
              <Avatar person={member} />
              <div>
                <h3>{member.displayName}</h3>
                <Rating person={member} />
              </div>
            </div>
            <p>{member.location}</p>
            <p>{member.bio}</p>
            <small className="mt-3">
              You can learn {shared('TEACH')} and teach {shared('LEARN')} in return.
            </small>
            {['TEACH', 'LEARN'].map((dir) => (
              <div key={dir} className="mt-4">
                <small>{dir === 'TEACH' ? 'Can teach' : 'Wants to learn'}</small>
                <div className="row mt-1">
                  {member.skills
                    .filter((s) => s.direction === dir)
                    .map((s) => (
                      <span key={s.skillId} className={'tag ' + dir}>
                        {s.name}
                      </span>
                    ))}
                </div>
              </div>
            ))}
            <div className="mt-auto pt-5">
              {waiting ? (
                <Link to="/requests">Request pending →</Link>
              ) : (
                <button
                  className="primary"
                  onClick={() => act('/swap-requests/to/' + id, 'post', null, 'Request sent')}
                >
                  Send request <ArrowUpRight size={16} />
                </button>
              )}
            </div>
            <Link className="mt-3 text-sm" to={'/reviews/' + id}>
              View reviews
            </Link>
          </article>
        )
      })}
    </div>
  )
  const discover = matches.length ? (
    matchCards
  ) : (
    <Empty>
      Choose skills to teach and learn. When another member wants the reverse, you’ll see them here.{' '}
      <Link to="/skills">Edit skills →</Link>
    </Empty>
  )
  return discover
}
