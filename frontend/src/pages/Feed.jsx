import { useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { Heart, MessageCircle, PenLine, Plus, X, LoaderCircle } from 'lucide-react'
import Avatar from '../components/Avatar'
import ConfirmAction from '../components/ConfirmAction'
import { request, explain } from '../api'
import './feed.css'

const kinds = {
  QUESTION: 'Question',
  TIP: 'Learning tip',
  ACHIEVEMENT: 'Achievement',
  LEARNING_REQUEST: 'Learning request',
  TEACHING_OFFER: 'Teaching offer',
}
function Modal({ title, close, children }) {
  const ref = useRef(null)
  useEffect(() => {
    const el = ref.current
    el.showModal()
    return () => el.close()
  }, [])
  return (
    <dialog ref={ref} className="feed-modal" aria-label={title} onCancel={close}>
      <div className="row justify-between mb-5">
        <h3>{title}</h3>
        <button type="button" aria-label="Close" onClick={close}>
          <X size={20} />
        </button>
      </div>
      {children}
    </dialog>
  )
}

function Editor({ post, data, close, saved }) {
  const [busy, set] = useState(false),
    [error, fail] = useState('')
  async function submit(e) {
    e.preventDefault()
    const input = Object.fromEntries(new FormData(e.currentTarget))
    input.skillId = Number(input.skillId) || null
    if (!input.content.trim()) return fail('Write something first.')
    set(true)
    try {
      await request(post.id ? '/posts/' + post.id : '/posts', post.id ? 'put' : 'post', input)
      saved()
    } catch (e) {
      fail(explain(e))
    } finally {
      set(false)
    }
  }
  return (
    <Modal title={post.id ? 'Edit post' : 'Create a learning post'} close={close}>
      <form onSubmit={submit}>
        <label>
          Share with the community
          <textarea
            name="content"
            maxLength={2000}
            required
            rows={5}
            defaultValue={post.content}
            placeholder="Ask a question or share what you learned…"
          />
        </label>
        <label>
          Post type
          <select name="type" defaultValue={post.type}>
            {Object.entries(kinds).map(([k, v]) => (
              <option value={k} key={k}>
                {v}
              </option>
            ))}
          </select>
        </label>
        <label>
          Skill
          <select name="skillId" defaultValue={post.skillId || ''}>
            <option value="">No tag</option>
            {data.catalog.map((s) => (
              <option key={s.id} value={s.id}>
                {s.name}
              </option>
            ))}
          </select>
        </label>
        <label>
          Post language
          <select name="language" defaultValue={post.language || data.community.selected[0]}>
            {data.community.languages.map((l) => (
              <option key={l}>{l}</option>
            ))}
          </select>
        </label>
        {error && <div role="alert">{error}</div>}
        <button className="primary" disabled={busy}>
          {post.id ? 'Save post' : 'Publish'}
        </button>
      </form>
    </Modal>
  )
}

function PostCard({ post, me, edit, reload, block }) {
  const path = '/posts/' + post.id
  const [comments, show] = useState(null),
    [draft, type] = useState(''),
    [busy, set] = useState(false),
    [error, fail] = useState(''),
    [report, flag] = useState(false)
  const [more, next] = useState(false)
  async function run(fn) {
    if (busy) return
    fail('')
    set(true)
    try {
      await fn()
    } catch (e) {
      fail(explain(e))
    } finally {
      set(false)
    }
  }
  async function thread(older = false) {
    const rows = await request(path + '/comments' + (older ? '?before=' + comments.at(-1).id : ''))
    show(older ? [...comments, ...rows] : rows)
    next(rows.length === 20)
  }
  async function change(url, method, body) {
    await request(url, method, body)
    if (url.includes('/comments')) {
      type('')
      await thread()
    }
    reload((url === path && method === 'delete') || url.endsWith('/reports'))
  }
  return (
    <article className="card post-card">
      <div className="row">
        <Avatar person={post} />
        <div className="grow">
          <Link to={'/reviews/' + post.authorId}>{post.displayName}</Link>
          <small className="block">
            {new Date(post.createdAt).toLocaleString()} · {post.language}
          </small>
        </div>
        <span className="tag TEACH">{kinds[post.type]}</span>
      </div>
      <p className="post-text">{post.content}</p>
      {post.skillName && <strong className="plain">#{post.skillName}</strong>}
      <fieldset disabled={busy}>
        <div className="post-actions">
          <button
            aria-pressed={post.liked}
            onClick={() => run(() => change(path + '/like', post.liked ? 'delete' : 'put'))}
          >
            <Heart size={17} fill={post.liked ? 'currentColor' : 'none'} />
            {post.likeCount} {post.liked ? 'Liked' : 'Like'}
          </button>
          <button
            aria-expanded={!!comments}
            onClick={() => (comments ? show(null) : run(() => thread()))}
          >
            <MessageCircle size={17} />
            {post.commentCount} Comments
          </button>
          {post.authorId === me.id ? (
            <>
              <button onClick={edit}>
                <PenLine size={16} />
                Edit
              </button>
              <ConfirmAction
                action="deletePost"
                onConfirm={() => run(() => change(path, 'delete'))}
              >
                Delete
              </ConfirmAction>
            </>
          ) : (
            <>
              <button onClick={() => flag(true)}>Report</button>
              <ConfirmAction action="block" onConfirm={() => block(post.authorId)}>
                Block
              </ConfirmAction>
            </>
          )}
        </div>
        {comments && (
          <section className="thread">
            <form
              className="flex gap-2"
              onSubmit={(e) => {
                e.preventDefault()
                if (draft.trim()) run(() => change(path + '/comments', 'post', { body: draft }))
              }}
            >
              <input
                required
                aria-label="Comment"
                placeholder="Add a comment…"
                value={draft}
                onChange={(e) => type(e.target.value)}
                maxLength={1000}
              />
              <button className="secondary" disabled={!draft.trim()}>
                Send
              </button>
            </form>
            {comments.map((c) => (
              <div className="reply" key={c.id}>
                <b>{c.displayName}</b> {c.body}{' '}
                {c.authorId === me.id && (
                  <ConfirmAction
                    action="deleteComment"
                    className="plain"
                    onConfirm={() => run(() => change('/comments/' + c.id, 'delete'))}
                  >
                    Remove
                  </ConfirmAction>
                )}
              </div>
            ))}
            {more && (
              <button className="plain" onClick={() => run(() => thread(true))}>
                Older comments
              </button>
            )}
          </section>
        )}
        {report && (
          <Modal title="Report this post" close={() => flag(false)}>
            <form
              onSubmit={(e) => {
                e.preventDefault()
                const reason = e.currentTarget.reason.value
                run(async () => {
                  await change(path + '/reports', 'post', { reason })
                  flag(false)
                })
              }}
            >
              <label>
                Reason
                <select name="reason">
                  <option>Spam</option>
                  <option>Harassment</option>
                  <option>Unsafe content</option>
                  <option>Misleading information</option>
                </select>
              </label>
              <p>This will save your report for review and hide this post from your feed.</p>
              <button className="primary">Submit report</button>
              {error && <div role="alert">{error}</div>}
            </form>
          </Modal>
        )}
      </fieldset>
      {error && !report && <div role="alert">{error}</div>}
    </article>
  )
}

export default function Feed({ data, act }) {
  const [params, search] = useSearchParams()
  const id = params.get('post'),
    mine = params.has('mine'),
    lang = params.get('language') || '',
    page = Number(params.get('page')) || 0
  const [result, set] = useState(null),
    [error, fail] = useState(''),
    [revision, bump] = useState(0),
    [editing, edit] = useState(null)
  const reload = () => bump((n) => n + 1)
  const url = id
    ? '/posts/' + Number(id)
    : (mine ? '/users/' + data.me.id + '/posts' : '/posts/feed') +
      '?' +
      new URLSearchParams({ page, language: lang })
  useEffect(() => {
    let alive = true
    fail('')
    request(url)
      .then((r) => {
        if (alive) set({ url, ...(id ? { posts: [r] } : r) })
      })
      .catch((e) => {
        if (alive) fail(explain(e))
      })
    return () => {
      alive = false
    }
  }, [url, revision, data.me, id])
  const move = (n) => {
    search({ ...(mine ? { mine: 1 } : {}), language: lang, page: n })
    window.scrollTo(0, 0)
  }
  return (
    <section className="feed">
      <div className="feed-intro">
        <div>
          <small>SKILLSWAP COMMUNITY</small>
          <h1>Learn together</h1>
          <p>Ask a question, share a tip or offer a lesson.</p>
        </div>
        <button className="primary" onClick={() => edit({ language: lang || undefined })}>
          <Plus size={18} />
          New post
        </button>
      </div>
      <div className="feed-tabs">
        <button aria-pressed={!mine && !id} onClick={() => search({})}>
          All posts
        </button>
        <button aria-pressed={mine} onClick={() => search({ mine: 1 })}>
          My posts
        </button>
        {!id && (
          <select
            aria-label="Filter post language"
            value={lang}
            onChange={(e) => search({ ...(mine ? { mine: 1 } : {}), language: e.target.value })}
          >
            <option value="">All languages</option>
            {data.community.languages.map((l) => (
              <option key={l}>{l}</option>
            ))}
          </select>
        )}
      </div>
      {error ? (
        <div role="alert">
          {error} <button onClick={reload}>Retry</button>
        </div>
      ) : result?.url !== url ? (
        <LoaderCircle className="animate-spin" />
      ) : (
        <>
          {!result.posts.length && (
            <div className="empty">No posts here yet. Start a conversation with a question.</div>
          )}
          {result.posts.map((p) => (
            <PostCard
              key={p.id}
              post={p}
              me={data.me}
              edit={() => edit(p)}
              reload={(removed) => (removed && id ? search({}) : reload())}
              block={async (member) => {
                if ((await act('/users/' + member + '/block', 'put', null, 'Member blocked')) && id)
                  search({})
              }}
            />
          ))}
          {!id && (
            <div className="row justify-between">
              {page > 0 && (
                <button className="secondary" onClick={() => move(page - 1)}>
                  Previous
                </button>
              )}
              {result.hasNext && (
                <button className="secondary ml-auto" onClick={() => move(page + 1)}>
                  Next posts
                </button>
              )}
            </div>
          )}
        </>
      )}
      {editing && (
        <Editor
          post={editing}
          data={data}
          close={() => edit(null)}
          saved={() => {
            edit(null)
            if (!editing.id) search({})
            reload()
          }}
        />
      )}
    </section>
  )
}
