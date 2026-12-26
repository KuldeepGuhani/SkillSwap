import { Star } from 'lucide-react'
export const date = (v) =>
  new Date(v).toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' })
export const label = (v) => v.toLowerCase().replaceAll('_', ' ')
export function Empty({ children }) {
  return <div className="empty">{children}</div>
}
export function Rating({ person }) {
  return (
    <small className="inline-flex items-center gap-1">
      <Star size={15} fill="#ffca57" color="#d0900b" />
      {person.reviewCount
        ? person.averageRating + ' · ' + person.reviewCount + ' reviews'
        : 'No ratings yet'}
    </small>
  )
}
