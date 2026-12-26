import Feed from './Feed'
import Discover from './Discover'
import Skills from './Skills'
import Matches from './Matches'
import Dashboard from './Dashboard'
import { Reviews } from './Reviews'
import SwapRows from '../components/SwapRows'
export default function Page({ data, page, act }) {
  const {
    me,
    skills,
    catalog,
    matches,
    people,
    received,
    sent,
    active,
    history,
    reviews,
    reviewed,
    notices,
  } = data
  const mine = people[me.id]

  const ready = [...sent, ...received].filter(
    (r) => r.status === 'ACCEPTED' && ![...active, ...history].some((s) => s.requestId === r.id),
  )
  const rows = (list, group) => (
    <SwapRows list={list} group={group} me={me} people={people} reviewed={reviewed} act={act} />
  )
  switch (page) {
    case 'feed':
      return <Feed data={data} act={act} />
    case 'discover':
      return <Discover data={data} act={act} />
    case 'skills':
      return <Skills skills={skills} catalog={catalog} act={act} />
    case 'matches':
      return <Matches page={page} data={data} act={act} />
    case 'requests':
      return (
        <>
          <h2>Received</h2>
          {rows(received, 'Requests')}
          <h2>Sent</h2>
          {rows(sent, 'Requests')}
        </>
      )
    case 'sessions':
      return (
        <>
          <h2>Ready to start</h2>
          {rows(ready, 'Ready')}
          <h2>Active</h2>
          {rows(active, 'Active')}
          <h2>History</h2>
          {rows(history, 'History')}
        </>
      )
    case 'reviews':
      return <Reviews mine={mine} reviews={reviews} />
    default:
      return <Dashboard data={data} act={act} rows={rows} />
  }
}
