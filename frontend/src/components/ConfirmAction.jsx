import { useRef } from 'react'
import { CheckCheck, CircleX, Trash2, Undo2, X } from 'lucide-react'
import './confirm.css'

const prompts = {
  deletePost: {
    icon: Trash2,
    title: 'Delete this post?',
    detail: 'Its comments and likes will also be removed.',
    confirm: 'Delete post',
    cancel: 'Keep post',
  },
  deleteComment: {
    icon: Trash2,
    title: 'Remove this comment?',
    detail: 'Your comment will disappear for everyone.',
    confirm: 'Remove comment',
    cancel: 'Keep comment',
  },
  block: {
    icon: CircleX,
    title: 'Block this member?',
    detail:
      'Hide each other in the feed, matches and discovery. New messages and swap requests will stop. Existing sessions and chat history remain.',
    confirm: 'Block member',
    cancel: 'Go back',
  },
  complete: {
    icon: CheckCheck,
    title: 'Complete this session?',
    detail: 'The session will move to History. You and your partner can then leave reviews.',
    confirm: 'Complete session',
    cancel: 'Keep active',
  },
  cancel: {
    icon: Undo2,
    title: 'Cancel this request?',
    detail: 'Your partner will be notified and won’t be able to accept this request.',
    confirm: 'Cancel request',
    cancel: 'Keep request',
  },
  reject: {
    icon: CircleX,
    title: 'Decline this request?',
    detail: 'Your partner will be notified. You can still arrange a new swap later.',
    confirm: 'Decline request',
    cancel: 'Go back',
  },
  remove: {
    icon: Trash2,
    title: 'Remove your photo?',
    detail: 'Your initial will appear in place of your profile photo.',
    confirm: 'Remove photo',
    cancel: 'Keep photo',
  },
}

export default function ConfirmAction({ action, onConfirm, children, className }) {
  const dialog = useRef(null)
  const prompt = prompts[action]
  const Icon = prompt?.icon
  const close = () => dialog.current.close()
  return (
    <>
      <button
        type="button"
        className={className}
        aria-haspopup={prompt ? 'dialog' : undefined}
        onClick={() => (prompt ? dialog.current.showModal() : onConfirm())}
      >
        {children}
      </button>
      {prompt && (
        <dialog
          ref={dialog}
          className="swap-confirm"
          aria-label={prompt.title}
          onKeyDown={(event) => event.stopPropagation()}
          onClick={(event) => {
            if (event.target === dialog.current) close()
          }}
        >
          <div className="confirm-content">
            <button
              type="button"
              className="confirm-close"
              aria-label="Close confirmation"
              onClick={close}
            >
              <X size={19} />
            </button>
            <span className={'confirm-icon ' + action}>
              <Icon size={34} />
            </span>
            <h2>{prompt.title}</h2>
            <p>{prompt.detail}</p>
            <div className="confirm-buttons">
              <button type="button" className="secondary" onClick={close}>
                {prompt.cancel}
              </button>
              <button
                type="button"
                className={'primary ' + action}
                onClick={() => {
                  close()
                  onConfirm()
                }}
              >
                {prompt.confirm}
              </button>
            </div>
          </div>
        </dialog>
      )}
    </>
  )
}
