import React, { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import { Search, MapPin, Star, ArrowRight } from 'lucide-react'
import { request, explain } from '../api'
import ConfirmAction from '../components/ConfirmAction'
import Avatar from '../components/Avatar'

const defaults = {
  language: '',
  q: '',
  location: '',
  teach: 0,
  learn: 0,
  rating: 0,
  sort: 'NAME',
  page: 0,
}

export default function Discover({ data, act }) {
  const [query, set] = useState(defaults)
  const [result, show] = useState(null)
  const [error, fail] = useState('')
  const [retry, again] = useState(0)
  useEffect(() => {
    let active = true
    fail('')
    show(null)
    const timer = setTimeout(async () => {
      try {
        const value = await request('/users/discover?' + new URLSearchParams(query))
        if (active) show(value)
      } catch (e) {
        if (active) fail(explain(e))
      }
    }, 280)
    return () => {
      active = false
      clearTimeout(timer)
    }
  }, [query, retry, data.me])
  function input(name) {
    return {
      value: query[name],
      onChange: (e) => set({ ...query, page: 0, [name]: e.target.value }),
    }
  }
  const change = (page) => {
    set({ ...query, page })
    window.scrollTo(0, 0)
  }
  return (
    <section className="discover">
      <h1>Find a learning partner</h1>
      <p>Browse other members or use Matches to find people who want to swap skills with you.</p>
      <p className="text-sm">Language filters use the learning languages members save in My profile.</p>
      <div className="filters card">
        <label className="search">
          Name or skill
          <div className="field">
            <Search />
            <input
              type="search"
              placeholder="Search members or skills"
              maxLength={100}
              {...input('q')}
            />
          </div>
        </label>
        <label>
          Location
          <div className="field">
            <MapPin />
            <input placeholder="Any location" maxLength={100} {...input('location')} />
          </div>
        </label>
        {['teach', 'learn'].map((key) => (
          <label key={key}>
            {key === 'teach' ? 'Can teach' : 'Wants to learn'}
            <select {...input(key)}>
              <option value="0">Any skill</option>
              {data.catalog.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name}
                </option>
              ))}
            </select>
          </label>
        ))}
        <label>
          Language
          <select aria-label="Learning language" {...input('language')}>
            <option value="">Any language</option>
            {data.community.languages.map((l) => (
              <option key={l} value={l}>{l}</option>
            ))}
          </select>
        </label>
        <label>
          Minimum rating
          <select {...input('rating')}>
            <option value="0">All ratings</option>
            {[3, 4, 4.5, 5].map((r) => (
              <option value={r} key={r}>
                {r} stars & up
              </option>
            ))}
          </select>
        </label>
        <label>
          Sort by
          <select {...input('sort')}>
            <option value="NAME">Name A–Z</option>
            <option value="RATING">Highest rated</option>
          </select>
        </label>
      </div>
      <div className="row justify-between my-5">
        <strong>
          {result
            ? result.total + ' member' + (result.total === 1 ? '' : 's')
            : error
              ? 'Search unavailable'
              : 'Searching…'}
        </strong>
        <button className="plain" onClick={() => set({ ...defaults })}>
          Clear filters
        </button>
      </div>
      {error ? (
        <div role="alert">
          {error} <button onClick={() => again(retry + 1)}>Retry</button>
        </div>
      ) : !result ? (
        <div className="cards">
          {[1, 2, 3].map((n) => (
            <div className="card h-48 motion-safe:animate-pulse bg-slate-100" key={n} />
          ))}
        </div>
      ) : !result.members.length ? (
        <div className="empty">
          {query.language
            ? `No other members match these filters with ${query.language} in their profile. Try Any language or clear the filters.`
            : 'No members found. Try a different skill or clear the filters.'}
        </div>
      ) : (
        <div className="cards">
          {result.members.map((m) => {
            const match = data.matches.some((user) => user.id === m.id)
            const pending = [...data.sent, ...data.received].some(
              (r) => r.status === 'PENDING' && [r.senderId, r.recipientId].includes(m.id),
            )
            return (
              <article className="card match" key={m.id}>
                <div className="row">
                  <Avatar person={m} />
                  <div>
                    <h3>{m.displayName}</h3>
                    <small className="row">
                      <Star size={15} fill="#ffca57" color="#b46714" />
                      {m.reviewCount ? m.averageRating + ' (' + m.reviewCount + ')' : 'New member'}
                    </small>
                  </div>
                </div>
                {m.location && (
                  <p className="row">
                    <MapPin size={15} />
                    {m.location}
                  </p>
                )}
                <small>Languages: {m.languages || 'Not set'}</small>
                {m.bio && <p>{m.bio}</p>}
                <small className="mt-4">Can teach</small>
                <span>{m.teaches || 'No skills selected'}</span>
                <small className="mt-3">Wants to learn</small>
                <span>{m.learns || 'No skills selected'}</span>
                <div className="mt-auto pt-5">
                  {pending ? (
                    <Link to="/requests">Request pending →</Link>
                  ) : match ? (
                    <button
                      className="primary"
                      onClick={() => act('/swap-requests/to/' + m.id, 'post', null, 'Request sent')}
                    >
                      Send request
                    </button>
                  ) : (
                    <small>Requests open when your skills match.</small>
                  )}
                  <Link className="row mt-3" to={'/reviews/' + m.id}>
                    View profile <ArrowRight size={15} />
                  </Link>
                  <ConfirmAction
                    action="block"
                    className="plain mt-3 text-sm"
                    onConfirm={() =>
                      act('/users/' + m.id + '/block', 'put', null, 'Member blocked')
                    }
                  >
                    Block member
                  </ConfirmAction>
                </div>
              </article>
            )
          })}
        </div>
      )}
      {result?.pages > 1 && (
        <div className="row justify-center mt-6">
          <button
            className="secondary"
            disabled={query.page === 0}
            onClick={() => change(query.page - 1)}
          >
            Previous
          </button>
          <span>
            {query.page + 1} / {result.pages}
          </span>
          <button
            className="secondary"
            disabled={query.page + 1 >= result.pages}
            onClick={() => change(query.page + 1)}
          >
            Next
          </button>
        </div>
      )}
    </section>
  )
}
