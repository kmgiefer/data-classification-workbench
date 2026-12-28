import { useState } from 'react'

import { deleteTag, listTags } from '../../api/tags'
import type { Tag, TagUsage } from '../../api/types'
import { Button } from '../../components/Button'
import { Dialog, DialogCloseButton } from '../../components/Dialog'
import { ErrorBanner } from '../../components/ErrorBanner'
import { formatCount } from '../../components/format'
import { TagChip } from '../../components/TagChip'
import { useAsync } from '../../hooks/useAsync'
import { useSave } from '../../hooks/useSave'
import { TagForm } from './TagForm'
import { withTag } from './tagList'
import styles from './TagsPage.module.css'

export function TagsPage() {
  const tags = useAsync(listTags)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [deleting, setDeleting] = useState<TagUsage | null>(null)

  function showSaved(saved: Tag) {
    tags.update((list) => withTag(list, saved))
    setEditingId(null)
  }

  return (
    <>
      <title>Tags | Data Classification Workbench</title>
      <h1>Tags</h1>
      {tags.status === 'loading' && <p role="status">Loading tags…</p>}
      {tags.status === 'error' && (
        <ErrorBanner error={tags.error}>
          <Button onClick={tags.reload}>Try again</Button>
        </ErrorBanner>
      )}
      {tags.status === 'ready' && (
        <>
          <TagForm onSaved={showSaved} />
          {tags.data.length === 0 ? (
            <p>
              No tags yet. Create one here, then assign it to columns on any dataset page. Tags can
              mark anything the classifications do not cover, such as a retention rule.
            </p>
          ) : (
            <ul className={styles.list}>
              {tags.data.map((tag) => (
                <li key={tag.id}>
                  {editingId === tag.id ? (
                    <TagForm tag={tag} onSaved={showSaved}>
                      <Button onClick={() => setEditingId(null)}>Cancel</Button>
                    </TagForm>
                  ) : (
                    <div className={styles.row}>
                      <TagChip tag={tag} />
                      <span className={styles.usage}>
                        {tag.columnCount === 0 ? 'Not used' : `On ${formatCount(tag.columnCount, 'column')}`}
                      </span>
                      <Button aria-label={`Edit ${tag.name}`} onClick={() => setEditingId(tag.id)}>
                        Edit
                      </Button>
                      <Button aria-label={`Delete ${tag.name}`} onClick={() => setDeleting(tag)}>
                        Delete
                      </Button>
                    </div>
                  )}
                </li>
              ))}
            </ul>
          )}
        </>
      )}
      {deleting && (
        <DeleteTagDialog
          tag={deleting}
          onClose={() => setDeleting(null)}
          onDeleted={() => {
            tags.update((list) => list.filter((tag) => tag.id !== deleting.id))
            setDeleting(null)
          }}
        />
      )}
    </>
  )
}

interface DeleteProps {
  tag: TagUsage
  onClose: () => void
  onDeleted: () => void
}

function DeleteTagDialog({ tag, onClose, onDeleted }: DeleteProps) {
  const { saving, error, save } = useSave()

  return (
    <Dialog title={`Delete “${tag.name}”?`} busy={saving} onClose={onClose}>
      <p>
        {tag.columnCount === 0
          ? 'No columns use this tag.'
          : `It will be removed from ${formatCount(tag.columnCount, 'column')}.`}{' '}
        This cannot be undone.
      </p>
      {error && <ErrorBanner error={error} />}
      <div className="dialog-actions">
        <DialogCloseButton disabled={saving}>Cancel</DialogCloseButton>
        <Button variant="danger" disabled={saving} onClick={() => save(() => deleteTag(tag.id), onDeleted)}>
          {saving ? 'Deleting…' : 'Delete tag'}
        </Button>
      </div>
    </Dialog>
  )
}
