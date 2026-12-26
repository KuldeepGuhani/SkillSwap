import React, { useEffect, useState } from 'react'
import { request } from '../api'

export default function Avatar({ person }) {
  const url = person.profileImageUrl
  const [src, setSrc] = useState(null)
  useEffect(() => {
    let active = true
    let blob
    setSrc(null)
    if (url?.startsWith('/api/users/')) {
      request(url.slice(4), 'get', undefined, true, 'blob')
        .then((file) => {
          if (active) {
            blob = URL.createObjectURL(file)
            setSrc(blob)
          }
        })
        .catch(() => {})
    } else if (url?.startsWith('https://') || url?.startsWith('blob:')) {
      setSrc(url)
    }
    return () => {
      active = false
      if (blob) URL.revokeObjectURL(blob)
    }
  }, [url])
  return src ? (
    <img
      className="avatar"
      alt=""
      referrerPolicy="no-referrer"
      src={src}
      onError={() => setSrc(null)}
    />
  ) : (
    <span className="avatar">{person.displayName.slice(0, 1).toUpperCase()}</span>
  )
}
