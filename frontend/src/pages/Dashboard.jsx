import React, { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import Avatar from '../components/Avatar'
import { Users, Video, Star, BookOpen, ArrowRight, ArrowUpRight } from 'lucide-react'
import Matches from './Matches'
export default function Dashboard({ data, act, rows }) {
  const { me, skills, matches, active, people, received } = data
  const mine = people[me.id]
  const pending = received.filter((r) => r.status === 'PENDING')
  return (
    <>
      <div className="hero">
        <div>
          <small>YOUR LEARNING SPACE</small>
          <h1>Hi, {me.displayName.split(' ')[0]}!</h1>
          <p>
            {skills.length
              ? 'Keep your skills up to date to find more partners.'
              : 'Start with one skill to teach and one to learn.'}
          </p>
          <Link to="/skills">
            {skills.length ? 'Manage my skills' : 'Choose my skills'} <ArrowRight size={17} />
          </Link>
        </div>
        <div className="motif">
          <BookOpen size={95} />
          <Star size={42} fill="#ffdb7b" />
        </div>
      </div>
      <div className="cards stats">
        {[
          ['matches', 'Matches', matches.length, Users],
          ['sessions', 'Active sessions', active.length, Video],
          ['reviews', 'My rating', mine.averageRating ?? '—', Star],
        ].map(([path, title, value, Icon]) => (
          <Link key={path} to={'/' + path} className="card row">
            <Icon />
            <div>
              <small>{title}</small>
              <h2>{value}</h2>
            </div>
            <ArrowUpRight className="ml-auto" size={16} />
          </Link>
        ))}
      </div>
      {pending.length > 0 && (
        <>
          <h2>Pending requests</h2>
          {rows(pending, 'Requests')}
        </>
      )}
      <h2 className="row justify-between">
        Your matches
        <Link className="text-sm" to="/matches">
          View all →
        </Link>
      </h2>
      <Matches data={data} act={act} />
    </>
  )
}
