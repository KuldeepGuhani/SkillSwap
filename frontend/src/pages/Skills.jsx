import { Check, Plus } from 'lucide-react'
export default function Skills({ skills, catalog, act }) {
  return (
    <>
      {['TEACH', 'LEARN'].map((dir) => (
        <section key={dir} className="card">
          <h3>{dir === 'TEACH' ? 'I can teach' : 'I want to learn'}</h3>
          <p>Click to add or remove a skill.</p>
          <div className="row mt-5">
            {catalog.map((s) => {
              const on = skills.some((x) => x.skillId === s.id && x.direction === dir)
              return (
                <button
                  key={s.id}
                  aria-pressed={on}
                  className={on ? 'primary' : 'secondary'}
                  onClick={() =>
                    act(
                      '/users/me/skills/' + s.id + '/' + dir,
                      on ? 'delete' : 'put',
                      null,
                      on ? 'Skill removed' : 'Skill added',
                    )
                  }
                >
                  {on ? <Check size={16} /> : <Plus size={16} />}
                  {s.name}
                </button>
              )
            })}
          </div>
        </section>
      ))}
    </>
  )
}
