import React, { useEffect, useRef, useState } from 'react'
import Avatar from './Avatar'
import { AccountLinks } from '../accountLinks'
import ConfirmAction from './ConfirmAction'
import { Camera } from 'lucide-react'

export default function Profile({ me, act, community }) {
  const accountLinks = React.useContext(AccountLinks)
  const [languages, selectLanguages] = useState(community.selected)
  const [file, choose] = useState(null)
  const [preview, setPreview] = useState(null)
  const [error, fail] = useState('')
  const picker = useRef(null)
  useEffect(() => {
    if (!file) {
      setPreview(null)
      return
    }
    const url = URL.createObjectURL(file)
    setPreview(url)
    return () => URL.revokeObjectURL(url)
  }, [file])
  function select(e) {
    const image = e.target.files[0]
    e.target.value = ''
    if (!image) return
    fail('')
    choose(null)
    if (!['image/jpeg', 'image/png'].includes(image.type) || image.size > 2097152) {
      fail('Choose a JPEG or PNG up to 2 MB.')
    } else choose(image)
  }
  async function upload() {
    const data = new FormData()
    data.append('file', file)
    if (await act('/users/me/photo', 'put', data, 'Photo saved')) choose(null)
  }
  const external = me.profileImageUrl?.startsWith('https://') ? me.profileImageUrl : ''
  return (
    <>
      {' '}
      <form
        className="card editor"
        onSubmit={(e) => {
          e.preventDefault()
          const data = Object.fromEntries(new FormData(e.currentTarget))
          data.profileImageUrl = data.profileImageUrl.trim() || null
          act('/users/me', 'put', data, 'Profile saved')
        }}
      >
        <div className="row photo">
          <Avatar person={preview ? { ...me, profileImageUrl: preview } : me} />
          <strong>{me.email}</strong>
        </div>
        {accountLinks && <div className="verification">
          {me.emailVerified ? (
            <small>✓ Email verified</small>
          ) : (
            <>
              <small>Email not verified</small>
              <button
                className="plain"
                type="button"
                onClick={() =>
                  act(
                    '/auth/resend-verification',
                    'post',
                    null,
                    'Check your email. Allow a minute between requests.',
                  )
                }
              >
                Send verification link
              </button>
            </>
          )}
        </div>}
        <input
          hidden
          type="file"
          accept="image/jpeg,image/png"
          aria-label="Profile photo"
          ref={picker}
          onChange={select}
        />
        <div className="row photo-tools">
          {file ? (
            <>
              <button type="button" className="secondary" onClick={upload}>
                Upload photo
              </button>
              <button type="button" className="plain" onClick={() => choose(null)}>
                Cancel
              </button>
            </>
          ) : (
            <>
              <button className="secondary" type="button" onClick={() => picker.current.click()}>
                <Camera size={16} />
                {me.profileImageUrl ? 'Replace' : 'Choose'} photo
              </button>
              {me.profileImageUrl && (
                <ConfirmAction
                  action="remove"
                  className="plain"
                  onConfirm={() => act('/users/me/photo', 'delete', null, 'Photo removed')}
                >
                  Remove
                </ConfirmAction>
              )}
            </>
          )}
        </div>
        <small>JPEG or PNG · 2 MB max · cropped square</small>
        {error && <div role="alert">{error}</div>}
        <label>
          Display name
          <input name="displayName" required maxLength={100} defaultValue={me.displayName} />
        </label>
        <label>
          About you
          <textarea name="bio" maxLength={500} defaultValue={me.bio} />
        </label>
        <label>
          Location
          <input name="location" maxLength={100} defaultValue={me.location} />
        </label>
        <details>
          <summary>Use a photo URL</summary>
          <label>
            Photo URL
            <input
              key={me.profileImageUrl}
              type="url"
              pattern="https://.*"
              name="profileImageUrl"
              placeholder="https://"
              maxLength={2048}
              defaultValue={external}
            />
          </label>
        </details>
        <button className="primary mt-4" disabled={!!file}>
          Save changes
        </button>
      </form>
      <section className="card mt-3">
        <h3>Learning languages</h3>
        <p>Choose the languages people can use to find you in Discover.</p>
        <div className="flex gap-2 flex-wrap my-4">
          {community.languages.map((name) => (
            <button
              type="button"
              key={name}
              aria-pressed={languages.includes(name)}
              className={languages.includes(name) ? 'primary' : 'secondary'}
              onClick={() =>
                selectLanguages(
                  languages.includes(name)
                    ? languages.filter((l) => l !== name)
                    : [...languages, name],
                )
              }
            >
              {name}
            </button>
          ))}
        </div>
        <button
          className="primary"
          onClick={() => act('/users/me/languages', 'put', { languages }, 'Languages updated')}
        >
          Save languages
        </button>
        {community.blocked.length > 0 && (
          <>
            <h3 className="mt-5">Blocked members</h3>
            {community.blocked.map((m) => (
              <div className="row justify-between mt-3" key={m.id}>
                {m.displayName}
                <button
                  className="plain"
                  onClick={() =>
                    act('/users/' + m.id + '/block', 'delete', null, 'Member unblocked')
                  }
                >
                  Unblock
                </button>
              </div>
            ))}
          </>
        )}
      </section>
    </>
  )
}
