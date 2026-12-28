import { useState } from 'react'

import { replaceColumnTags } from '../../api/columns'
import { listTags } from '../../api/tags'
import type { DatasetColumn } from '../../api/types'
import { Button } from '../../components/Button'
import { Dialog, DialogCloseButton } from '../../components/Dialog'
import { ErrorBanner } from '../../components/ErrorBanner'
import { RetryButton } from '../../components/RetryButton'
import { TagChip } from '../../components/TagChip'
import { useAsync } from '../../hooks/useAsync'
import { useSave } from '../../hooks/useSave'
import { TagForm } from '../tags/TagForm'
import { withTag } from '../tags/tagList'
import styles from './ColumnTags.module.css'

interface Props {
  column: DatasetColumn
  onChange: (column: DatasetColumn) => void
}

export function ColumnTags({ column, onChange }: Props) {
  const [editing, setEditing] = useState(false)
  const action = column.tags.length > 0 ? 'Edit tags' : 'Add tags'

  return (
    <div className={styles.tags}>
      {column.tags.length > 0 && (
        <ul aria-label={`Tags on ${column.name}`}>
          {column.tags.map((tag) => (
            <li key={tag.id}>
              <TagChip tag={tag} />
            </li>
          ))}
        </ul>
      )}
      <button
        type="button"
        className={styles.edit}
        aria-label={`${action} on ${column.name}`}
        onClick={() => setEditing(true)}
      >
        {action}
      </button>
      {editing && <TagDialog column={column} onChange={onChange} onClose={() => setEditing(false)} />}
    </div>
  )
}

function TagDialog({ column, onChange, onClose }: Props & { onClose: () => void }) {
  const tags = useAsync(listTags)
  const [selected, setSelected] = useState(() => new Set(column.tags.map((tag) => tag.id)))
  const { saving, error, save } = useSave()

  function toggle(id: number) {
    setSelected((previous) => {
      const next = new Set(previous)
      if (!next.delete(id)) {
        next.add(id)
      }
      return next
    })
  }

  function apply() {
    save(
      () => replaceColumnTags(column.id, [...selected]),
      (changed) => {
        onChange(changed)
        onClose()
      },
    )
  }

  return (
    <Dialog title={`Tags on ${column.name}`} busy={saving} onClose={onClose}>
      {tags.status === 'loading' && <p role="status">Loading tags…</p>}
      {tags.status === 'error' && (
        <ErrorBanner error={tags.error}>
          <RetryButton onRetry={tags.reload} />
        </ErrorBanner>
      )}
      {tags.status === 'ready' && (
        <div className={styles.dialog}>
          {tags.data.length === 0 ? (
            <p>No tags yet. Create the first one below.</p>
          ) : (
            <ul className={styles.options}>
              {tags.data.map((tag) => (
                <li key={tag.id}>
                  <label>
                    <input type="checkbox" checked={selected.has(tag.id)} onChange={() => toggle(tag.id)} />
                    <TagChip tag={tag} />
                  </label>
                </li>
              ))}
            </ul>
          )}
          <TagForm
            onSaved={(created) => {
              tags.update((list) => withTag(list, created))
              toggle(created.id)
            }}
          />
        </div>
      )}
      {error && <ErrorBanner error={error} />}
      <div className="dialog-actions">
        <DialogCloseButton disabled={saving}>Cancel</DialogCloseButton>
        <Button variant="primary" disabled={saving || tags.status !== 'ready'} onClick={apply}>
          {saving ? 'Saving…' : 'Apply tags'}
        </Button>
      </div>
    </Dialog>
  )
}
